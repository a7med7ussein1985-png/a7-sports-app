package com.a7.sports

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URLEncoder
import java.util.*

@Composable
fun isArabic() = LocalConfiguration.current.locales[0].language == "ar"

@Composable
fun glassCard() = CardDefaults.cardColors(
    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
    contentColor = MaterialTheme.colorScheme.onSurface
)

@Composable
fun cardBorder() = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))

@Composable
fun Crest(url: String?, size: Int = 32) {
    if (url == null) { Icon(Icons.Default.Shield, null, Modifier.size(size.dp), tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)); return }
    AsyncImage(model = url, imageLoader = Img.loader, contentDescription = null, modifier = Modifier.size(size.dp), contentScale = ContentScale.Fit)
}

fun compLabel(m: Match, ar: Boolean): String {
    if (!ar) return m.compName
    Tsdb.leagues.firstOrNull { "T" + it.id == m.compCode }?.let { return it.ar }
    return when (m.compCode) {
        "PL" -> "الدوري الإنجليزي الممتاز"; "PD" -> "الدوري الإسباني"; "SA" -> "الدوري الإيطالي"; "BL1" -> "الدوري الألماني"
        "FL1" -> "الدوري الفرنسي"; "CL" -> "دوري أبطال أوروبا"; "EL" -> "الدوري الأوروبي"; "DED" -> "الدوري الهولندي"
        "PPL" -> "الدوري البرتغالي"; "ELC" -> "التشامبيونشيب"; "BSA" -> "الدوري البرازيلي"; "WC" -> "كأس العالم"; "EC" -> "كأس أوروبا"
        else -> when {
            m.compName.contains("Premier", true) -> "الدوري الإنجليزي الممتاز"
            m.compName.contains("Primera", true) || m.compName.contains("La Liga", true) -> "الدوري الإسباني"
            m.compName.contains("Serie A", true) -> "الدوري الإيطالي"
            m.compName.contains("Bundesliga", true) -> "الدوري الألماني"
            m.compName.contains("Ligue 1", true) -> "الدوري الفرنسي"
            m.compName.contains("Champions", true) -> "دوري أبطال أوروبا"
            m.compName.contains("Europa", true) -> "الدوري الأوروبي"
            m.compName.contains("World Cup", true) -> "كأس العالم"
            else -> m.compName
        }
    }
}

fun isLive(m: Match) = m.status == "IN_PLAY" || m.status == "PAUSED"

/** Opens a web link; if no app can handle it, the app just does nothing instead of crashing. */
fun openLink(ctx: Context, url: String) {
    try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (e: Exception) { }
}

/** News shared by Home and News: cached copy shows first, then the live feeds replace it. */
/** The one search query, so a search started on Home lands on the matches screen already filled in. */
object SearchState { var q by mutableStateOf("") }

object NewsStore {
    var items by mutableStateOf<List<NewsItem>?>(null)
    var loading by mutableStateOf(false)
    private var last = 0L
    fun loadCached() {
        if (items != null) return
        val lists = FEEDS.map { f -> Api.newsCached(f.url, f.name) ?: emptyList() }
        val out = mutableListOf<NewsItem>()
        var i = 0
        while (out.size < 80 && lists.any { i < it.size }) { lists.forEach { if (i < it.size) out += it[i] }; i++ }
        // The same story often arrives from two feeds; the normaliser keeps the first one only.
        if (out.isNotEmpty()) items = dedupeNews(out)
    }
    suspend fun refresh(force: Boolean = false) {
        if (loading) return
        if (!force && System.currentTimeMillis() - last < 5 * 60_000L && items != null) return
        loading = true
        try {
            val r = loadNews(feeds())
            if (r.isNotEmpty()) { items = dedupeNews(r); last = System.currentTimeMillis() } else if (items == null) items = emptyList()
        } finally { loading = false }
    }
    /** Optional feed the member added in Settings (null when none). */
    var custom: Feed? = null
    fun feeds(): List<Feed> = FEEDS + listOfNotNull(custom)
    fun isLocal(n: NewsItem) = FEEDS.firstOrNull { it.name == n.source }?.local == true
}

@Composable
fun teamName(n: String) = Names.team(n, isArabic())

@Composable
fun SectionTitle(text: String) {
    // One heading style everywhere: an accent bar, then the title in the type scale, with the same
    // air above every section so the page reads as groups instead of one long column.
    Row(
        Modifier.fillMaxWidth().padding(top = Space.section, bottom = Space.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(3.dp).height(16.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.primary))
        Spacer(Modifier.width(Space.sm))
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun StarBtn(id: Int, favs: Set<Int>, onToggle: (Int) -> Unit) {
    IconButton(onClick = { if (id != 0) onToggle(id) }, modifier = Modifier.size(MinTouch)) {
        Icon(if (id in favs) Icons.Default.Star else Icons.Default.StarBorder, stringResource(if (id in favs) R.string.fav_remove else R.string.fav_add),
            tint = if (id in favs) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f), modifier = Modifier.size(20.dp))
    }
}

@Composable
fun MatchCard(m: Match, favs: Set<Int>, onToggle: (Match, Int) -> Unit, onClick: () -> Unit) {
    val ctx = LocalContext.current
    val time = S.df(ctx, "HH:mm").format(m.kickoff)
    // The score grows a little and settles back whenever it changes (the first value shown does not animate).
    // Members who turn animations off in the phone settings get no movement at all.
    val motion = reducedMotion()
    val bump = remember { Animatable(1f) }
    val seen = remember { BooleanArray(1) }
    LaunchedEffect(m.homeScore, m.awayScore) { if (seen[0] && !motion) { bump.snapTo(1.35f); bump.animateTo(1f) } else seen[0] = true }
    // One sentence for a screen reader instead of six separate pieces read one after another.
    val arCard = isArabic()
    // stringResource is composable, so the label is read before the sentence is built.
    val spokenStatus = when {
        isLive(m) -> stringResource(R.string.status_live)
        m.status == "FINISHED" -> stringResource(R.string.status_ft)
        else -> null
    }
    val spoken = buildString {
        append(Names.team(m.home, arCard)); append(" ")
        append(if (m.homeScore != null && m.awayScore != null) "${m.homeScore} - ${m.awayScore}" else S.df(ctx, "HH:mm").format(m.kickoff))
        append(" "); append(Names.team(m.away, arCard)); append("، "); append(compLabel(m, arCard))
        spokenStatus?.let { append("، ").append(it) }
    }
    Card(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = spoken }.clickable(onClick = onClick), shape = RoundedCornerShape(16.dp), colors = glassCard(), border = cardBorder()) {
        Row(Modifier.padding(Space.lg), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Crest(m.homeLogo); Spacer(Modifier.width(Space.sm)); Text(teamName(m.home), Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    StarBtn(m.homeId, favs) { onToggle(m, m.homeId) }
                }
                Spacer(Modifier.height(Space.sm))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Crest(m.awayLogo); Spacer(Modifier.width(Space.sm)); Text(teamName(m.away), Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    StarBtn(m.awayId, favs) { onToggle(m, m.awayId) }
                }
            }
            Spacer(Modifier.width(Space.sm))
            if (m.homeScore != null && m.awayScore != null) {
                Column(horizontalAlignment = Alignment.End) {
                    val scoreMod = Modifier.graphicsLayer { scaleX = bump.value; scaleY = bump.value }
                    Text("${m.homeScore}", scoreMod, fontWeight = FontWeight.Bold, fontSize = 18.sp); Spacer(Modifier.height(Space.xs)); Text("${m.awayScore}", scoreMod, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    if (isLive(m)) {
                        val pulse = if (motion) null else rememberInfiniteTransition(label = "live").animateFloat(0.4f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "la")
                        Text(stringResource(R.string.status_live), color = MaterialTheme.colorScheme.primary.copy(alpha = pulse?.value ?: 1f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    if (m.status == "FINISHED") Text(stringResource(R.string.status_ft), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            } else if (m.status == "POSTPONED" || m.status == "SUSPENDED" || m.status == "CANCELLED") {
                Text(stringResource(R.string.status_postponed), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
            } else Text(time, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
        }
        // Who scored last, named in the same Arabic feed the timeline uses. Absent when the match is not mapped.
        val lastGoal = S365.lastGoal(m)
        if (lastGoal != null && lastGoal.player.isNotBlank()) Row(Modifier.padding(start = Space.lg, end = Space.lg, bottom = Space.md)) {
            Text("\u26BD " + lastGoal.minute + "  " + lastGoal.player, fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchSheet(m: Match, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val ar = isArabic()
    var on by remember { mutableStateOf(Reminders.isSet(ctx, m.id)) }
    var det by remember { mutableStateOf<Detail?>(null) }
    var team by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var pred by remember { mutableStateOf(S.pred(ctx, m.id)) }
    var note by remember { mutableStateOf(S.note(ctx, m.id)) }
    var favs by remember { mutableStateOf(Favs.get(ctx)) }
    val isFd = m.id < 10_000_000_000L
    LaunchedEffect(m.id) { if (isFd) det = try { withContext(Dispatchers.IO) { Api.detail(m.id) } } catch (e: Exception) { null } }
    ModalBottomSheet(onDismissRequest = onClose, containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface) {
        team?.let { TeamSheet(it.first, it.second) { team = null } }
        Column(Modifier.padding(Space.lg).padding(bottom = Space.xl)) {
            Text("${Names.team(m.home, ar)} - ${Names.team(m.away, ar)}", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(compLabel(m, ar) + "  " + S.df(ctx, "EEE d/M HH:mm").format(m.kickoff), fontSize = 13.sp)
            // One clear follow button per team, full width and at least 48dp tall, instead of hunting for a small star.
            Row(Modifier.fillMaxWidth().padding(top = Space.md), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                listOf(m.homeId to m.home, m.awayId to m.away).forEach { (id, name) ->
                    val followed = id in favs
                    val label = if (followed) stringResource(R.string.following_team, Names.team(name, ar))
                                else stringResource(R.string.follow_team, Names.team(name, ar))
                    val mod = Modifier.weight(1f).heightIn(min = 48.dp)
                    val tap = { favs = Favs.toggle(ctx, id, name) }
                    if (followed) OutlinedButton(onClick = tap, modifier = mod) {
                        Icon(Icons.Default.Star, null, Modifier.size(18.dp)); Spacer(Modifier.width(Space.sm))
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    } else Button(onClick = tap, modifier = mod) {
                        Icon(Icons.Default.StarBorder, null, Modifier.size(18.dp)); Spacer(Modifier.width(Space.sm))
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            val venue = det?.venue ?: m.venue
            val round = det?.matchday ?: m.round
            Spacer(Modifier.height(Space.sm))
            venue?.let { Text("${stringResource(R.string.venue)}: $it", fontSize = 13.sp) }
            round?.let { Text("${stringResource(R.string.matchday)}: $it", fontSize = 13.sp) }
            det?.stage?.let { Text(it.replace('_', ' '), fontSize = 13.sp) }
            det?.referee?.let { Text("${stringResource(R.string.referee)}: $it", fontSize = 13.sp) }
            // Lineups and the event timeline need a licensed free source. Until one is chosen this says so plainly.
            Spacer(Modifier.height(Space.sm))
            Text(stringResource(R.string.match_events), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            val evs = remember(m.id) { mutableStateOf<List<MatchEvent>?>(null) }
            LaunchedEffect(m.id) {
                if (Sources.matchDetail.state == SourceState.AVAILABLE) evs.value = try { Sources.matchDetail.events(m.id) } catch (e: Exception) { emptyList() }
            }
            val shownEvents = evs.value
            if (shownEvents.isNullOrEmpty()) Text(stringResource(R.string.no_source_events), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            else shownEvents.forEach { e -> Text(e.minute.toString() + "'  " + e.player, fontSize = 12.sp) }
            // Broadcasters come from our own map in assets, not from a broadcaster API. A fallback rule or an old
            // season is shown as estimated, never as verified.
            Spacer(Modifier.height(Space.md))
            Text(stringResource(R.string.broadcast_title), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            val bi = remember(m.compCode) { Broadcast.lookup(m.compCode) }
            if (bi == null) {
                Text(stringResource(R.string.broadcast_none), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                bi.channels.forEach { ch ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Tv, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(Space.sm))
                        Text(ch.name, Modifier.weight(1f), fontSize = 13.sp)
                        if (ch.free) Text(stringResource(R.string.broadcast_free), fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    if (bi.verified) stringResource(R.string.broadcast_verified) + " " + (bi.verifiedAt ?: "")
                    else stringResource(R.string.broadcast_rights_note),
                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!bi.verified && bi.verifiedAt != null) Text(stringResource(R.string.broadcast_map_checked) + " " + bi.verifiedAt, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                bi.note?.let { Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            // The Arabic feed, when it has this match: scorer, cards and substitutions in order.
            val g365 = remember(m.id) { S365.gameFor(m) }
            if (g365 != null) {
                val ev365 = remember(g365.id) { mutableStateOf<List<GEvent>?>(null) }
                LaunchedEffect(g365.id) { ev365.value = try { S365.events(g365.id) } catch (e: Exception) { null } }
                val flow = ev365.value
                if (flow.isNullOrEmpty()) Text(if (ar) "\u0627\u0644\u0623\u062d\u062f\u0627\u062b \u0645\u0634 \u0645\u062a\u0627\u062d\u0629 \u062f\u0644\u0648\u0642\u062a\u064a" else "Match events are not available right now", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                else flow.forEach { e -> EventRow(e) }
            }
            TextButton(onClick = { Reader.open(Maps365.koraFor(m.compCode, m.compName), if (ar) "\u0643\u0648\u0631\u0629 \u0628\u0644\u0633" else "Kora Plus") }) {
                Icon(Icons.Default.OpenInNew, null, Modifier.size(16.dp)); Spacer(Modifier.width(Space.sm))
                Text((if (ar) "\u0643\u0648\u0631\u0629 \u0628\u0644\u0633: " else "Kora Plus: ") + (if (ar) "\u0627\u0644\u062f\u0648\u0631\u064a" else "competition"), fontSize = 13.sp)
            }
            // A club page on the same site, for the clubs we have a number for.
            listOf(m.home, m.away).forEach { club ->
                Maps365.koraTeamFor(club)?.let { url ->
                    TextButton(onClick = { Reader.open(url, Names.team(club, ar)) }) {
                        Icon(Icons.Default.OpenInNew, null, Modifier.size(16.dp)); Spacer(Modifier.width(Space.sm))
                        Text((if (ar) "\u0643\u0648\u0631\u0629 \u0628\u0644\u0633: " else "Kora Plus: ") + Names.team(club, ar), fontSize = 13.sp)
                    }
                }
            }
            if (!venue.isNullOrBlank()) TextButton(onClick = {
                try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(venue)))) } catch (e: Exception) { }
            }) { Icon(Icons.Default.Place, null, Modifier.size(18.dp)); Spacer(Modifier.width(Space.sm)); Text(stringResource(R.string.map_open)) }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it; S.setNote(ctx, m.id, it) },
                label = { Text(stringResource(R.string.note_label)) },
                modifier = Modifier.fillMaxWidth().padding(top = Space.sm),
                maxLines = 4
            )
            Spacer(Modifier.height(Space.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                if (m.homeId != 0) AssistChip(onClick = { team = m.homeId to m.home }, label = { Text(Names.team(m.home, ar), maxLines = 1) }, leadingIcon = { Icon(Icons.Default.Groups, null, Modifier.size(16.dp)) })
                if (m.awayId != 0) AssistChip(onClick = { team = m.awayId to m.away }, label = { Text(Names.team(m.away, ar), maxLines = 1) }, leadingIcon = { Icon(Icons.Default.Groups, null, Modifier.size(16.dp)) })
            }
            val future = m.kickoff.time > System.currentTimeMillis()
            if (future || pred.isNotBlank()) {
                Text(stringResource(R.string.predict), fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.padding(top = Space.sm))
                // A hint from the last five results on the phone. It says plainly that it is an estimate.
                val hint = remember(m.id) {
                    val store = Store.all()
                    formSuggestion(lastFive(m.home, store), lastFive(m.away, store))
                }
                if (hint != null && future) {
                    val hintText = when (hint) {
                        "1" -> Names.team(m.home, ar); "2" -> Names.team(m.away, ar); else -> stringResource(R.string.draw)
                    }
                    Text(stringResource(R.string.pred_hint, hintText), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    listOf("1" to Names.team(m.home, ar), "X" to stringResource(R.string.draw), "2" to Names.team(m.away, ar)).forEach { (k, n) ->
                        FilterChip(pred == k, { if (future) { pred = if (pred == k) "" else k; S.setPred(ctx, m.id, pred) } }, { Text(n, maxLines = 1, fontSize = 12.sp) })
                    }
                }
            }
            Spacer(Modifier.height(Space.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                Button(onClick = { on = !on; Reminders.set(ctx, m, on) }, enabled = m.kickoff.time > System.currentTimeMillis()) {
                    Icon(Icons.Default.NotificationsActive, null); Spacer(Modifier.width(Space.sm))
                    Text(stringResource(if (on) R.string.reminder_on else R.string.remind))
                }
                OutlinedButton(onClick = {
                    val q = URLEncoder.encode("${m.home} vs ${m.away} highlights", "UTF-8")
                    openLink(ctx, "https://www.youtube.com/results?search_query=$q")
                }) { Icon(Icons.Default.PlayCircle, null); Spacer(Modifier.width(Space.sm)); Text(stringResource(R.string.highlights)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                TextButton(onClick = {
                    val txt = "${Names.team(m.home, ar)} - ${Names.team(m.away, ar)}\n${compLabel(m, ar)}  ${S.df(ctx, "EEE d/M HH:mm").format(m.kickoff)}\nA7 SPORTS"
                    ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, txt), null))
                }) { Icon(Icons.Default.Share, null, Modifier.size(18.dp)); Spacer(Modifier.width(Space.sm)); Text(stringResource(R.string.share)) }
                TextButton(onClick = {
                    val i = Intent(Intent.ACTION_INSERT, android.provider.CalendarContract.Events.CONTENT_URI)
                        .putExtra(android.provider.CalendarContract.Events.TITLE, "${m.home} - ${m.away}")
                        .putExtra(android.provider.CalendarContract.Events.EVENT_LOCATION, m.venue ?: "")
                        .putExtra(android.provider.CalendarContract.EXTRA_EVENT_BEGIN_TIME, m.kickoff.time)
                        .putExtra(android.provider.CalendarContract.EXTRA_EVENT_END_TIME, m.kickoff.time + 110 * 60_000L)
                    try { ctx.startActivity(i) } catch (e: Exception) { }
                }) { Icon(Icons.Default.Event, null, Modifier.size(18.dp)); Spacer(Modifier.width(Space.sm)); Text(stringResource(R.string.add_calendar)) }
                TextButton(onClick = { openLink(ctx, "https://www.scorebat.com/") }) { Text(stringResource(R.string.video_hub)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamSheet(id: Int, name: String, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val ar = isArabic()
    val ms = Store.all().filter { it.homeId == id || it.awayId == id }
    val done = ms.filter { it.homeScore != null && it.awayScore != null && it.status == "FINISHED" }.takeLast(5)
    val next = ms.filter { it.kickoff.time > System.currentTimeMillis() }
    ModalBottomSheet(onDismissRequest = onClose, containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface) {
        Column(Modifier.padding(Space.lg).padding(bottom = Space.xl), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            Text(Names.team(name, ar), fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text(stringResource(R.string.form), fontWeight = FontWeight.SemiBold)
            if (done.isEmpty()) Text(stringResource(R.string.no_data), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                done.forEach { x ->
                    val h = x.homeId == id
                    val gf = (if (h) x.homeScore else x.awayScore) ?: 0; val ga = (if (h) x.awayScore else x.homeScore) ?: 0
                    val (l, c) = when { gf > ga -> "W" to Color(0xFF2E9E5B); gf < ga -> "L" to Color(0xFFD64545); else -> "D" to Color(0xFF8A94A6) }
                    Box(Modifier.size(30.dp).clip(androidx.compose.foundation.shape.CircleShape).background(c), Alignment.Center) { Text(l, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                }
            }
            done.reversed().forEach { x -> Text("${Names.team(x.home, ar)} ${x.homeScore} - ${x.awayScore} ${Names.team(x.away, ar)}", fontSize = 13.sp) }
            Text(stringResource(R.string.player_stats), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = Space.sm))
            Text(stringResource(R.string.no_source_stats), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.next_up), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = Space.sm))
            if (next.isEmpty()) Text(stringResource(R.string.no_data), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            next.take(4).forEach { x -> Text(S.df(ctx, "EEE d/M HH:mm").format(x.kickoff) + "  " + Names.team(x.home, ar) + " - " + Names.team(x.away, ar), fontSize = 13.sp) }
        }
    }
}

@Composable
fun PredsScreen() {
    val ctx = LocalContext.current
    val ar = isArabic()
    val preds = S.allPreds(ctx)
    val all = Store.all().associateBy { it.id }
    val rows = preds.mapNotNull { (id, p) -> all[id]?.let { it to p } }.sortedByDescending { it.first.kickoff }
    fun res(m: Match): String? = if (m.status == "FINISHED" && m.homeScore != null && m.awayScore != null) (if (m.homeScore > m.awayScore) "1" else if (m.homeScore < m.awayScore) "2" else "X") else null
    val settled = rows.filter { res(it.first) != null }
    val ok = settled.count { res(it.first) == it.second }
    LazyColumn(contentPadding = PaddingValues(Space.md), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        item { Section(stringResource(R.string.predictions)) {
            Text("$ok / ${settled.size}", fontWeight = FontWeight.Black, fontSize = 28.sp, color = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.pred_note), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } }
        if (rows.isEmpty()) item {
            Box(Modifier.fillMaxWidth().height(200.dp)) {
                EmptyState(title = stringResource(R.string.empty_preds_title), body = stringResource(R.string.empty_preds_body), icon = Icons.Default.EmojiEvents)
            }
        }
        items(rows) { (m, p) ->
            val r = res(m)
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = glassCard(), border = cardBorder()) {
                Row(Modifier.padding(Space.md), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${Names.team(m.home, ar)} - ${Names.team(m.away, ar)}", fontWeight = FontWeight.SemiBold)
                        Text(if (r != null) "${m.homeScore} - ${m.awayScore}" else S.df(ctx, "EEE d/M HH:mm").format(m.kickoff), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(p, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    if (r != null) Icon(if (r == p) Icons.Default.CheckCircle else Icons.Default.Cancel, stringResource(if (r == p) R.string.pred_right else R.string.pred_wrong), tint = if (r == p) Color(0xFF2E9E5B) else Color(0xFFD64545), modifier = Modifier.padding(start = Space.sm))
                }
            }
        }
    }
}

@Composable
fun rememberFavs(): Pair<Set<Int>, (Match, Int) -> Unit> {
    val ctx = LocalContext.current
    var favs by remember { mutableStateOf(Favs.get(ctx)) }
    val ar = isArabic()
    val toggle: (Match, Int) -> Unit = { m, id ->
        val nm = if (id == m.homeId) m.home else m.away
        favs = Favs.toggle(ctx, id, nm)
        Favs.sync(ctx, Store.all())
    }
    return favs to toggle
}

@Composable
fun HomeScreen(goTab: (Int) -> Unit) {
    val ctx = LocalContext.current
    val ar = isArabic()
    var selected by remember { mutableStateOf<Match?>(null) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val (favs, toggle) = rememberFavs()
    LaunchedEffect(Unit) { NewsStore.loadCached(); NewsStore.refresh() }
    LaunchedEffect(Unit) { while (true) { delay(30_000); now = System.currentTimeMillis() } }
    val hiddenLg = S.hiddenLeagues(ctx)
    // Scope is about which football, not which language: everything, global leagues, or the local ones.
    var scopeSel by remember { mutableIntStateOf(0) }
    val all = Store.all().filter { it.compCode !in hiddenLg }
        .filter { scopeSel == 0 || (scopeSel == 2) == isLocalComp(it.compName) }
    val live = all.filter { isLive(it) }
    val upcoming = all.filter { it.kickoff.time > now }.take(6)
    val mine = all.filter { (it.homeId in favs || it.awayId in favs) && (it.kickoff.time > now - 3 * 3600_000L) }.take(5)
    val loading = Store.fd == null && Tsdb.matches.isEmpty() && !Store.fdError
    val scope = rememberCoroutineScope()
    LazyColumn(contentPadding = PaddingValues(Space.md), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        item {
            // The same search as the matches screen: type here, press search, and the results open there.
            var q by remember { mutableStateOf("") }
            OutlinedTextField(
                q, { q = it }, singleLine = true,
                placeholder = { Text(stringResource(R.string.search_hint)) },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = {
                    if (q.isNotBlank()) { SearchState.q = q; goTab(1) }
                }),
                modifier = Modifier.fillMaxWidth().padding(horizontal = Space.xs)
            )
        }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = Space.xs), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                FilterChip(scopeSel == 0, { scopeSel = 0 }, { Text(stringResource(R.string.all), maxLines = 1) })
                FilterChip(scopeSel == 1, { scopeSel = if (scopeSel == 1) 0 else 1 }, { Text(stringResource(R.string.global_news), maxLines = 1) })
                FilterChip(scopeSel == 2, { scopeSel = if (scopeSel == 2) 0 else 2 }, { Text(stringResource(R.string.local), maxLines = 1) })
            }
        }
        if (loading) item { Box(Modifier.fillMaxWidth().height(220.dp)) { LoadingState() } }
        // How fresh the list is, so nobody has to guess whether it updated.
        if (Store.lastAt > 0) item {
            Text(stringResource(R.string.last_update) + " " + S.df(ctx, "HH:mm").format(Date(Store.lastAt)),
                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = Space.xs))
        }
        // A day with nothing on says so and offers the way on, instead of a blank stretch.
        if (!loading && !Store.fdError && all.isEmpty()) item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = glassCard(), border = cardBorder()) {
                Column(Modifier.padding(Space.lg), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    Text(stringResource(R.string.home_empty), fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.home_empty_body), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = { goTab(1) }) { Text(stringResource(R.string.home_empty_action)) }
                }
            }
        }
        item { TriviaCard() }
        item { Live365Section() }
        if (!loading && all.isEmpty()) item {
            Box(Modifier.fillMaxWidth().height(260.dp)) {
                when {
                    !Fd.hasKey -> NeedsKeyState()
                    Store.fdError -> ErrorState(onRetry = { scope.launch { Store.refresh() } })
                    else -> EmptyState(title = stringResource(R.string.empty_title), body = stringResource(R.string.empty_matches_body), icon = Icons.Default.SportsSoccer)
                }
            }
        }
        if (live.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.live_now)) }
            items(live, key = { "l${it.id}" }) { MatchCard(it, favs, toggle) { selected = it } }
        }
        if (mine.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.my_matches)) }
            items(mine, key = { "m${it.id}" }) { m ->
                val mins = ((m.kickoff.time - now) / 60_000L).coerceAtLeast(0)
                Column {
                if (m.kickoff.time > now) Text(stringResource(R.string.starts_in) + " " + (if (mins >= 60) "${mins / 60}${stringResource(R.string.h_short)} " else "") + "${mins % 60}${stringResource(R.string.m_short)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                MatchCard(m, favs, toggle) { selected = m }
                }
            }
        }
        if (upcoming.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.next_up)) }
            items(upcoming, key = { "u${it.id}" }) { m ->
                Column {
                Text(S.df(ctx, "EEE d/M").format(m.kickoff) + "  " + compLabel(m, ar), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                MatchCard(m, favs, toggle) { selected = m }
                }
            }
            item { TextButton(onClick = { goTab(1) }) { Text(stringResource(R.string.matches)) } }
        }
        val n = NewsStore.items
        if (!n.isNullOrEmpty()) {
            item { SectionTitle(stringResource(R.string.headlines)) }
            items(n.take(5), key = { "n${it.link}" }) { NewsCard(it) }
            item { TextButton(onClick = { goTab(3) }) { Text(stringResource(R.string.news)) } }
        }
    }
    selected?.let { MatchSheet(it) { selected = null } }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MatchesScreen() {
    val ctx = LocalContext.current
    val ar = isArabic()
    var offset by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<Match?>(null) }
    var league by remember { mutableStateOf<String?>(null) }
    var onlyFav by remember { mutableStateOf(false) }
    val (favs, toggle) = rememberFavs()
    var tick by remember { mutableStateOf(System.currentTimeMillis()) } // refreshed every 30 s for the countdown
    LaunchedEffect(Unit) { while (true) { delay(30_000L); tick = System.currentTimeMillis() } }
    val tz = S.timeZone(ctx)
    val day = S.df(ctx, "yyyy-MM-dd")
    val cal = Calendar.getInstance(tz).apply { add(Calendar.DAY_OF_YEAR, offset) }
    val d = day.format(cal.time)
    val all = Store.all()
    var q by remember { mutableStateOf(SearchState.q) }
    // A search handed over from another screen is used once, then cleared so it does not come back.
    LaunchedEffect(Unit) { SearchState.q = "" }
    var team by remember { mutableStateOf<Pair<Int, String>?>(null) }
    val searching = q.isNotBlank()
    // Local only: the fixtures already loaded plus the scorer tables already cached. No network call is made by a search.
    val players = remember(q, all) { if (q.isBlank()) emptyList() else Api.cachedPlayers() }
    val found = remember(q, all, ar) { localSearch(q, all, players, ar) }
    val l = if (searching) found.matches else all.filter { day.format(it.kickoff) == d }
    val waiting = Store.fd == null && Tsdb.matches.isEmpty() && !Store.fdError
    val scope = rememberCoroutineScope()
    // Scope is about which football, not which language: global leagues, or the local ones. Language stays the language setting.
    var scopeSel by remember { mutableIntStateOf(0) }
    Column {
        OutlinedTextField(q, { q = it }, singleLine = true, placeholder = { Text(stringResource(R.string.search_hint)) }, leadingIcon = { Icon(Icons.Default.Search, null) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = Space.md, vertical = 2.dp))
        LazyRow(Modifier.fillMaxWidth().padding(horizontal = Space.sm, vertical = Space.xs), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            items((-1..7).toList()) { o ->
                val c = Calendar.getInstance(tz).apply { add(Calendar.DAY_OF_YEAR, o) }
                val label = when (o) {
                    -1 -> stringResource(R.string.yesterday)
                    0 -> stringResource(R.string.today)
                    1 -> stringResource(R.string.tomorrow)
                    else -> S.df(ctx, "EEE d/M").format(c.time)
                }
                FilterChip(offset == o, { offset = o }, { Text(label) })
            }
        }
        if (Tsdb.loading) Row(Modifier.padding(horizontal = Space.md), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(12.dp), strokeWidth = 2.dp); Spacer(Modifier.width(Space.sm))
            Text(stringResource(R.string.loading_leagues), fontSize = 11.sp)
        }
        if (!searching && l.isNotEmpty()) {
            LazyRow(Modifier.fillMaxWidth().padding(horizontal = Space.sm), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                item { FilterChip(onlyFav, { onlyFav = !onlyFav }, { Text(stringResource(R.string.favorites)) }, leadingIcon = { Icon(Icons.Default.Star, null, Modifier.size(16.dp)) }) }
                item { FilterChip(scopeSel == 1, { scopeSel = if (scopeSel == 1) 0 else 1 }, { Text(stringResource(R.string.global_news)) }) }
                item { FilterChip(scopeSel == 2, { scopeSel = if (scopeSel == 2) 0 else 2 }, { Text(stringResource(R.string.local)) }) }
                item { FilterChip(league == null, { league = null }, { Text(stringResource(R.string.all)) }) }
                items(orderedComps(l.map { it.compName }).mapNotNull { name -> l.firstOrNull { it.compName == name } }) { m ->
                    FilterChip(league == m.compName, { league = if (league == m.compName) null else m.compName }, { Text(compLabel(m, ar)) })
                }
            }
        }
        val shown = l.filter { (league == null || it.compName == league) && (!onlyFav || it.homeId in favs || it.awayId in favs) && (scopeSel == 0 || (scopeSel == 2) == isLocalComp(it.compName)) }
        when {
            searching -> if (found.isEmpty) {
                EmptyState(
                    title = stringResource(R.string.no_results_title),
                    body = stringResource(R.string.no_results_body, q.trim()),
                    icon = Icons.Default.Search
                )
            } else LazyColumn(contentPadding = PaddingValues(Space.md), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                if (found.teams.isNotEmpty()) {
                    item { SectionTitle(stringResource(R.string.search_teams)) }
                    items(found.teams, key = { "st${it.id}" }) { t ->
                        Card(Modifier.fillMaxWidth().clickable { team = t.id to t.name }, shape = RoundedCornerShape(16.dp), colors = glassCard(), border = cardBorder()) {
                            Row(Modifier.padding(Space.md), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Shield, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(Space.md))
                                Text(Names.team(t.name, ar), Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                if (found.players.isNotEmpty()) {
                    item { SectionTitle(stringResource(R.string.search_players)) }
                    items(found.players, key = { "sp${it.name}|${it.team}" }) { p ->
                        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = glassCard(), border = cardBorder()) {
                            Row(Modifier.padding(Space.md), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Person, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(Space.md))
                                Column(Modifier.weight(1f)) {
                                    Text(p.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (p.team.isNotBlank()) Text(Names.team(p.team, ar), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                if (found.matches.isNotEmpty()) {
                    item { SectionTitle(stringResource(R.string.matches)) }
                    items(found.matches, key = { "sm${it.id}" }) { m ->
                        Column {
                            Text(S.df(ctx, "EEE d/M HH:mm").format(m.kickoff) + "  " + compLabel(m, ar), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            MatchCard(m, favs, toggle) { selected = m }
                        }
                    }
                }
                item {
                    Text(stringResource(R.string.search_local_note), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(Space.sm))
                }
            }
            waiting -> LoadingState()
            shown.isEmpty() -> when {
                !Fd.hasKey -> NeedsKeyState()
                Store.fdError && all.isEmpty() -> ErrorState(onRetry = { scope.launch { Store.refresh() } })
                else -> EmptyState(title = stringResource(R.string.no_matches), body = stringResource(R.string.empty_matches_body), icon = Icons.Default.SportsSoccer)
            }
            else -> LazyColumn(contentPadding = PaddingValues(Space.md), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                shown.groupBy { it.compName }.toList().sortedWith(compareBy({ competitionRank(it.first) }, { it.first })).forEach { (comp, ms) ->
                    stickyHeader(key = "h$comp") {
                        Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(vertical = Space.xs), verticalAlignment = Alignment.CenterVertically) {
                            Crest(ms.first().compLogo, 24); Spacer(Modifier.width(Space.sm))
                            Text(compLabel(ms.first(), ar), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    items(ms, key = { it.id }) { m ->
                        val mins = ((m.kickoff.time - tick) / 60_000L).coerceAtLeast(0)
                        Column {
                            if (m.kickoff.time > tick) Text(stringResource(R.string.starts_in) + " " + (if (mins >= 60) "${mins / 60}${stringResource(R.string.h_short)} " else "") + "${mins % 60}${stringResource(R.string.m_short)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            MatchCard(m, favs, toggle) { selected = m }
                        }
                    }
                }
            }
        }
    }
    selected?.let { MatchSheet(it) { selected = null } }
    team?.let { (id, name) -> TeamSheet(id, name) { team = null } }
}

private data class TableDef(val label: String, val labelAr: String, val fd: String?, val lg: LeagueDef?, val s365: Int? = null)

@Composable
fun TablesScreen() {
    val ar = isArabic()
    val ctx = LocalContext.current
    val defs = remember {
        // The two Egyptian competitions come from the Arabic feed: football-data.org carries no Egyptian league at all.
        listOf(TableDef("Egyptian Premier League", "الدوري المصري", null, null, 552),
               TableDef("Egyptian Professionals League", "دوري المحترفين المصري", null, null, 6994)) +
        Tsdb.leagues.filter { it.country != "AF" }.map { TableDef(it.en, it.ar, null, it) } + listOf(
            TableDef("Premier League", "الدوري الإنجليزي", "PL", null), TableDef("La Liga", "الدوري الإسباني", "PD", null),
            TableDef("Serie A", "الدوري الإيطالي", "SA", null), TableDef("Bundesliga", "الدوري الألماني", "BL1", null),
            TableDef("Ligue 1", "الدوري الفرنسي", "FL1", null), TableDef("Champions League", "دوري أبطال أوروبا", "CL", null),
            TableDef("Brasileirao", "الدوري البرازيلي", "BSA", null), TableDef("Championship", "التشامبيونشيب الإنجليزي", "ELC", null),
            TableDef("Eredivisie", "الدوري الهولندي", "DED", null), TableDef("Primeira Liga", "الدوري البرتغالي", "PPL", null)
        )
    }
    var sel by remember { mutableIntStateOf(0) }
    var scorersMode by remember { mutableStateOf(false) }
    var rows by remember { mutableStateOf<List<StandRow>?>(null) }
    var scorers by remember { mutableStateOf<List<Scorer>?>(null) }
    var err by remember { mutableStateOf(false) }
    var retryKey by remember { mutableIntStateOf(0) }
    val d = defs[sel]
    LaunchedEffect(sel, scorersMode, retryKey) {
        err = false
        if (d.s365 != null) {
            if (scorersMode) {
                scorers = withContext(Dispatchers.IO) { try { S365.scorers(d.s365) } catch (e: Exception) { null } }
                if (scorers == null) { err = true; scorers = emptyList() }
            } else {
                rows = withContext(Dispatchers.IO) { try { S365.table(d.s365) } catch (e: Exception) { null } }
                if (rows == null) { err = true; rows = emptyList() }
            }
        } else if (scorersMode && d.fd != null) {
            scorers = withContext(Dispatchers.IO) { Api.scorersCached(d.fd) }
            try { scorers = withContext(Dispatchers.IO) { Api.scorers(d.fd) } } catch (e: Exception) { if (scorers == null) { err = true; scorers = emptyList() } }
        } else {
            rows = withContext(Dispatchers.IO) { if (d.fd != null) Api.standingsCached(d.fd) else null }
            try { rows = withContext(Dispatchers.IO) { if (d.lg != null) Tsdb.table(d.lg) else Api.standings(d.fd!!) } } catch (e: Exception) { if (rows == null) { err = true; rows = emptyList() } }
        }
    }
    Column {
        LazyRow(Modifier.fillMaxWidth().padding(Space.sm), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            items((defs.indices).toList()) { i -> FilterChip(sel == i, { sel = i; rows = null; scorers = null; if (defs[i].fd == null) scorersMode = false }, { Text(if (ar) defs[i].labelAr else defs[i].label) }) }
        }
        if (d.fd != null || d.s365 != null) Row(Modifier.padding(horizontal = Space.sm), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            FilterChip(!scorersMode, { scorersMode = false }, { Text(stringResource(R.string.table)) })
            FilterChip(scorersMode, { scorersMode = true }, { Text(stringResource(R.string.scorers)) })
        }
        if (scorersMode && (d.fd != null || d.s365 != null)) {
            val s = scorers
            when {
                s == null -> LoadingState()
                s.isEmpty() -> if (d.s365 == null && !Fd.hasKey) NeedsKeyState() else ErrorState(onRetry = { scorers = null; retryKey++ })
                else -> LazyColumn(contentPadding = PaddingValues(horizontal = 12.dp)) {
                    items(s.withIndex().toList()) { (i, x) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = Space.sm), verticalAlignment = Alignment.CenterVertically) {
                            Text("${i + 1}", Modifier.width(28.dp))
                            Column(Modifier.weight(1f)) { Text(x.name, fontWeight = FontWeight.SemiBold, maxLines = 1); Text(Names.team(x.team, ar), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            Text("${x.goals}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 18.sp)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    }
                }
            }
            return@Column
        }
        val r = rows
        when {
            r == null -> LoadingState()
            err || r.isEmpty() -> if (d.s365 == null && !Fd.hasKey) NeedsKeyState() else ErrorState(onRetry = { rows = null; retryKey++ })
            else -> LazyColumn(contentPadding = PaddingValues(horizontal = 12.dp)) {
                item {
                    TextButton(onClick = {
                        ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/csv").putExtra(Intent.EXTRA_TEXT, standingsCsv(r)), null))
                    }) { Icon(Icons.Default.Share, null, Modifier.size(18.dp)); Spacer(Modifier.width(Space.sm)); Text(stringResource(R.string.share_table)) }
                    TextButton(onClick = { TableImage.share(ctx, if (ar) d.labelAr else d.label, r) }) {
                        Icon(Icons.Default.Image, null, Modifier.size(18.dp)); Spacer(Modifier.width(Space.sm)); Text(stringResource(R.string.share_image))
                    }
                }
                if (d.lg != null && r.size <= 5) item { Text(stringResource(R.string.data_limited), fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary) }
                item {
                    Row(Modifier.fillMaxWidth().padding(vertical = Space.sm)) {
                        Text("#", Modifier.width(28.dp), fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(Space.xxl)); Spacer(Modifier.weight(1f))
                        listOf("P", "W", "D", "L", "GD", "Pts").forEach { Text(it, Modifier.width(34.dp), fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                }
                items(r) { x ->
                    // Zones are named, not only coloured: a screen reader and a colour-blind member get the same meaning.
                    val zone = zoneOf(x.pos, r.size)
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(4.dp).height(26.dp).clip(RoundedCornerShape(2.dp)).background(
                            when (zone) { Zone.TITLE -> MaterialTheme.colorScheme.primary; Zone.RELEGATION -> MaterialTheme.colorScheme.error; else -> Color.Transparent }))
                        Spacer(Modifier.width(Space.xs))
                        Text("${x.pos}", Modifier.width(24.dp))
                        Crest(x.crest, 24); Spacer(Modifier.width(Space.sm))
                        Text(Names.team(x.team, ar), Modifier.weight(1f).clickable { TeamOpen.name = x.team }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val form = remember(x.team, r) { lastFive(x.team, Store.all()) }
                        if (form.isNotEmpty()) Text(form.joinToString(" "), fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, modifier = Modifier.padding(end = Space.xs))
                        if (zone != Zone.NONE) Text(
                            if (zone == Zone.TITLE) stringResource(R.string.zone_title) else stringResource(R.string.zone_down),
                            fontSize = 10.sp, color = if (zone == Zone.TITLE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                        listOf(x.played, x.won, x.draw, x.lost, x.gd).forEach { Text("$it", Modifier.width(34.dp), fontSize = 12.sp) }
                        Text("${x.pts}", Modifier.width(34.dp), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                }
            }
        }
    }
}

@Composable
fun NewsCard(n: NewsItem, onSavedChange: () -> Unit = {}) {
    val ctx = LocalContext.current
    var liked by remember(n.link) { mutableStateOf(S.likes(ctx).contains(n.link)) }
    var saved by remember(n.link) { mutableStateOf(SavedNews.has(ctx, n.link)) }
    Card(Modifier.fillMaxWidth().clickable { Reader.open(n.link, n.title) }, shape = RoundedCornerShape(16.dp), colors = glassCard(), border = cardBorder()) {
        Row(Modifier.padding(Space.lg), verticalAlignment = Alignment.CenterVertically) {
            if (n.image != null && !S.saver(ctx) && !S.hideImages(ctx)) { AsyncImage(model = n.image, contentDescription = null, imageLoader = Img.loader, modifier = Modifier.size(96.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop); Spacer(Modifier.width(Space.md)) }
            Column(Modifier.weight(1f)) {
                Text(n.title, fontWeight = FontWeight.SemiBold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Text(n.date.take(22), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row {
                    IconButton(onClick = { liked = S.toggleLike(ctx, n.link) }) {
                        Icon(if (liked) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = stringResource(if (liked) R.string.unlike else R.string.like))
                    }
                    IconButton(onClick = { saved = SavedNews.toggle(ctx, n); onSavedChange() }) {
                        Icon(if (saved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, contentDescription = stringResource(if (saved) R.string.unsave_news else R.string.save_news))
                    }
                    IconButton(onClick = { Speech.say(ctx, n.title) }) {
                        Icon(Icons.Default.VolumeUp, contentDescription = stringResource(R.string.read_aloud))
                    }
                }
            }
        }
    }
}

@Composable
fun NewsScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var cat by remember { mutableIntStateOf(0) } // 0 all, 1 local, 2 world
    var topic by remember { mutableStateOf<String?>(null) } // transfer, injury, match
    var mine by remember { mutableStateOf(false) } // only headlines that mention a followed team
    val teamNames = remember { Favs.get(ctx).flatMap { id -> val nm = Favs.name(ctx, id); listOf(nm, Names.team(nm, true)) }.filter { it.isNotBlank() }.distinct() }
    LaunchedEffect(Unit) {
        NewsStore.loadCached(); NewsStore.refresh(true)
        // The broadcaster map refreshes itself from the published file; the bundled copy is the offline fallback.
        Broadcast.load(ctx); if (isOnline(ctx)) Broadcast.refresh(ctx)
    }
    val news = NewsStore.items
    val pool = NewsStore.feeds().filter { cat == 0 || (cat == 1) == it.local }
    Column {
        Row(Modifier.padding(horizontal = Space.sm), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            FilterChip(cat == 0, { cat = 0 }, { Text(stringResource(R.string.all)) })
            FilterChip(cat == 1, { cat = 1 }, { Text(stringResource(R.string.local)) })
            FilterChip(cat == 2, { cat = 2 }, { Text(stringResource(R.string.global_news)) })
        }
        LazyRow(Modifier.fillMaxWidth().padding(horizontal = Space.sm), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            item { FilterChip(topic == null, { topic = null }, { Text(stringResource(R.string.all)) }) }
            item { FilterChip(topic == "transfer", { topic = if (topic == "transfer") null else "transfer" }, { Text(stringResource(R.string.topic_transfer)) }) }
            item { FilterChip(topic == "injury", { topic = if (topic == "injury") null else "injury" }, { Text(stringResource(R.string.topic_injury)) }) }
            item { FilterChip(topic == "match", { topic = if (topic == "match") null else "match" }, { Text(stringResource(R.string.topic_match)) }) }
            item { FilterChip(mine, { mine = !mine }, { Text(stringResource(R.string.my_teams)) }) }
        }
        if (NewsStore.loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = Space.md))
        val names = pool.map { it.name }.toSet()
        val l = news?.filter { it.source in names && (topic == null || newsCategory(it.title) == topic) && (!mine || mentionsTeam(it.title, teamNames)) }
        when {
            l == null -> LoadingState()
            l.isEmpty() -> if (!isOnline(ctx)) ErrorState(onRetry = { scope.launch { NewsStore.refresh(true) } })
                else EmptyState(
                    title = stringResource(R.string.empty_title),
                    body = stringResource(R.string.empty_news_body),
                    icon = Icons.Default.Newspaper,
                    actionLabel = stringResource(R.string.retry),
                    onAction = { scope.launch { NewsStore.refresh(true) } }
                )
            else -> LazyColumn(contentPadding = PaddingValues(Space.md), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                items(l, key = { it.link }) { NewsCard(it) }
            }
        }
    }
}

@Composable
fun MoreScreen(open: (String) -> Unit) {
    val items = listOf(
        Triple(Icons.Default.Tv, R.string.channels, "channels"), Triple(Icons.Default.Star, R.string.my_teams, "favs"), Triple(Icons.Default.EmojiEvents, R.string.predictions, "preds"),
        Triple(Icons.Default.Bookmark, R.string.saved_news, "saved"),
        Triple(Icons.Default.Settings, R.string.settings, "settings"), Triple(Icons.Default.Info, R.string.about, "about")
    )
    LazyColumn(contentPadding = PaddingValues(Space.md), verticalArrangement = Arrangement.spacedBy(Space.md)) {
        item {
            Card(Modifier.fillMaxWidth().clickable { open("fixtures") }, shape = RoundedCornerShape(16.dp), colors = glassCard(), border = cardBorder()) {
                Row(Modifier.padding(Space.lg), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(Space.lg))
                    Text(if (isArabic()) "\u0645\u0628\u0627\u0631\u064a\u0627\u062a \u0627\u0644\u0646\u0647\u0627\u0631\u062f\u0629" else "Today's fixtures", Modifier.weight(1f), fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Icon(Icons.Default.ChevronRight, null)
                }
            }
        }
        items(items) { (ic, label, key) ->
            Card(Modifier.fillMaxWidth().clickable { open(key) }, shape = RoundedCornerShape(16.dp), colors = glassCard(), border = cardBorder()) {
                Row(Modifier.padding(Space.lg), verticalAlignment = Alignment.CenterVertically) {
                    Icon(ic, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(Space.lg))
                    Text(stringResource(label), Modifier.weight(1f), fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Icon(Icons.Default.ChevronRight, null)
                }
            }
        }
    }
}

@Composable
fun FavsScreen() {
    val ctx = LocalContext.current
    val ar = isArabic()
    var favs by remember { mutableStateOf(Favs.get(ctx)) }
    var mutes by remember { mutableStateOf(S.muted(ctx)) }
    if (favs.isEmpty()) { EmptyState(title = stringResource(R.string.no_favs), body = stringResource(R.string.empty_favs_body), icon = Icons.Default.Star); return }
    val now = System.currentTimeMillis()
    var order by remember(favs) { mutableStateOf(Favs.ordered(ctx, favs)) }
    LazyColumn(contentPadding = PaddingValues(Space.md), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        items(order) { id ->
            val nm = Favs.name(ctx, id)
            val since = Favs.addedAt(ctx, id)
            val muted = id in mutes
            val pos = order.indexOf(id)
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = glassCard(), border = cardBorder()) {
                Row(Modifier.padding(Space.md), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(Names.team(nm.ifBlank { "#$id" }, ar), fontWeight = FontWeight.SemiBold)
                        if (since > 0) Text(stringResource(R.string.since_date, S.df(ctx, "d/M/yyyy").format(java.util.Date(since))), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (since > 0 && now - since >= 30L * 24 * 3600_000L) Text(stringResource(R.string.badge_days), fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                        if (muted) Text(stringResource(R.string.muted_note), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { Favs.move(ctx, order, id, true); order = Favs.ordered(ctx, favs) }, enabled = pos > 0) {
                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = stringResource(R.string.move_up))
                    }
                    IconButton(onClick = { Favs.move(ctx, order, id, false); order = Favs.ordered(ctx, favs) }, enabled = pos < order.size - 1) {
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = stringResource(R.string.move_down))
                    }
                    IconButton(onClick = { S.setMuted(ctx, id, !muted); mutes = S.muted(ctx) }) {
                        Icon(if (muted) Icons.Default.NotificationsOff else Icons.Default.Notifications, contentDescription = stringResource(if (muted) R.string.unmute else R.string.mute))
                    }
                    IconButton(onClick = { favs = Favs.toggle(ctx, id, nm) }) { Icon(Icons.Default.Star, contentDescription = stringResource(R.string.fav_remove), tint = MaterialTheme.colorScheme.primary) }
                }
            }
        }
    }
}

@Composable
fun SavedScreen() {
    val ctx = LocalContext.current
    var list by remember { mutableStateOf(SavedNews.list(ctx)) }
    if (list.isEmpty()) { EmptyState(title = stringResource(R.string.saved_empty), body = stringResource(R.string.empty_saved_body), icon = Icons.Default.Bookmark); return }
    LazyColumn(contentPadding = PaddingValues(Space.md), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        items(list, key = { it.link }) { n -> NewsCard(n) { list = SavedNews.list(ctx) } }
    }
}

@Composable
fun AboutScreen() {
    LazyColumn(contentPadding = PaddingValues(Space.lg), verticalArrangement = Arrangement.spacedBy(Space.md)) {
        item { Text("A7 SPORTS", fontWeight = FontWeight.Black, fontSize = 22.sp, color = MaterialTheme.colorScheme.primary) }
        item { Text("A7MED7USSEIN", fontWeight = FontWeight.Bold, fontSize = 15.sp) }
        item { Text(stringResource(R.string.about_text), fontSize = 14.sp) }
        item { Text(stringResource(R.string.sources_list), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item { Text(stringResource(R.string.channels_note), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item {
            Section(stringResource(R.string.privacy_title)) { Text(stringResource(R.string.privacy_text), fontSize = 13.sp) }
        }
        item {
            Section(stringResource(R.string.faq_title)) {
                Text(stringResource(R.string.faq_q1), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(stringResource(R.string.faq_a1), fontSize = 13.sp)
                Text(stringResource(R.string.faq_q2), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(stringResource(R.string.faq_a2), fontSize = 13.sp)
                Text(stringResource(R.string.faq_q3), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(stringResource(R.string.faq_a3), fontSize = 13.sp)
                Text(stringResource(R.string.faq_q4), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(stringResource(R.string.faq_a4), fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun ChannelsScreen() {
    val ctx = LocalContext.current
    val groups = remember { JSONObject(ctx.assets.open("channels.json").bufferedReader().readText()).getJSONArray("groups") }
    LazyColumn(contentPadding = PaddingValues(Space.md), verticalArrangement = Arrangement.spacedBy(Space.md)) {
        item { Text(stringResource(R.string.channels_note), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items((0 until groups.length()).toList()) { gi ->
            val g = groups.getJSONObject(gi)
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = glassCard(), border = cardBorder()) {
                Column(Modifier.padding(Space.md)) {
                    Text(g.getString("title"), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(g.getString("sat"), fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                    Text(g.getString("note"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val tps = g.getJSONArray("transponders")
                    for (ti in 0 until tps.length()) {
                        val t = tps.getJSONObject(ti)
                        Spacer(Modifier.height(Space.md))
                        val pol = t.getString("pol").take(1)
                        val sr = t.optString("sr"); val fec = t.optString("fec")
                        Text("${t.getString("freq")} $pol  " + listOf(sr, fec).filter { it.isNotBlank() }.joinToString(" "), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.secondary)
                        t.optString("mod").takeIf { it.isNotBlank() }?.let { Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        val chs = t.getJSONArray("channels")
                        for (ci in 0 until chs.length()) {
                            val c = chs.getJSONObject(ci)
                            Row(Modifier.padding(top = Space.xs), verticalAlignment = Alignment.CenterVertically) {
                                val logo = c.optString("logo")
                                if (logo.isNotBlank() && logo != "null") Crest(logo, 28) else Icon(Icons.Default.Tv, null, Modifier.size(28.dp))
                                Spacer(Modifier.width(Space.sm)); Text(c.getString("name"), fontSize = 14.sp, modifier = Modifier.weight(1f))
                                if (c.has("enc")) {
                                    val enc = c.optBoolean("enc")
                                    Text(stringResource(if (enc) R.string.enc else R.string.fta), fontSize = 10.sp,
                                        color = if (enc) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(Space.sm))
                    Text("${stringResource(R.string.source)}: ${g.getString("source")}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = glassCard(), border = cardBorder()) {
        Column(Modifier.padding(Space.lg), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            Text(title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

/** Leagues that can be shown or hidden on Home: code used in Match.compCode, English name, Arabic name. */
private val homeLeagueList: List<Triple<String, String, String>> by lazy {
    listOf(
        Triple("PL", "Premier League", "الدوري الإنجليزي الممتاز"), Triple("PD", "La Liga", "الدوري الإسباني"),
        Triple("SA", "Serie A", "الدوري الإيطالي"), Triple("BL1", "Bundesliga", "الدوري الألماني"),
        Triple("FL1", "Ligue 1", "الدوري الفرنسي"), Triple("CL", "Champions League", "دوري أبطال أوروبا"),
        Triple("DED", "Eredivisie", "الدوري الهولندي"), Triple("PPL", "Primeira Liga", "الدوري البرتغالي")
    ) + Tsdb.leagues.map { Triple("T" + it.id, it.en, it.ar) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(themeMode: String, setTheme: (String) -> Unit) {
    val ctx = LocalContext.current
    val ar = isArabic()
    val scope = rememberCoroutineScope()
    var hiddenSet by remember { mutableStateOf(S.hiddenLeagues(ctx)) }
    var feed by remember { mutableStateOf(S.feedUrl(ctx)) }
    var feedBad by remember { mutableStateOf(false) }
    var crashNote by remember { mutableStateOf(false) }
    var updState by remember { mutableIntStateOf(0) } // 0 idle, 1 checking, 2 newer found, 3 up to date, 4 failed
    var updTag by remember { mutableStateOf("") }
    var lang by remember { mutableStateOf(S.lang(ctx)) }
    var region by remember { mutableStateOf(S.region(ctx)) }
    var tz by remember { mutableStateOf(S.tz(ctx)) }
    var notif by remember { mutableStateOf(S.notif(ctx)) }
    var lead by remember { mutableIntStateOf(S.lead(ctx)) }
    var tone by remember { mutableStateOf(S.tone(ctx)) }
    var key by remember { mutableStateOf(S.key(ctx)) }
    var sound by remember { mutableStateOf(S.introSound(ctx)) }
    var autoFav by remember { mutableStateOf(S.autoFav(ctx)) }
    var cleared by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val u = r.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            S.setTone(ctx, u?.toString() ?: ""); tone = S.tone(ctx); Reminders.ensureChannel(ctx)
        }
    }
    val locate: () -> Unit = { locateRegion(ctx) { r -> S.applyRegion(ctx, r); region = r.code; tz = r.tz } }
    val locPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) locate() }
    val zones = listOf("auto" to stringResource(R.string.tz_auto), "Africa/Cairo" to (if (ar) "القاهرة" else "Cairo"), "Asia/Riyadh" to (if (ar) "الرياض" else "Riyadh"),
        "Asia/Dubai" to (if (ar) "دبي" else "Dubai"), "Asia/Qatar" to (if (ar) "الدوحة" else "Doha"), "Africa/Casablanca" to (if (ar) "الدار البيضاء" else "Casablanca"),
        "Africa/Tunis" to (if (ar) "تونس" else "Tunis"), "Africa/Algiers" to (if (ar) "الجزائر" else "Algiers"), "Europe/London" to (if (ar) "لندن" else "London"))
    LazyColumn(contentPadding = PaddingValues(Space.md), verticalArrangement = Arrangement.spacedBy(Space.md)) {
        item {
            Section(stringResource(R.string.language)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    listOf("sys" to stringResource(R.string.lang_sys), "en" to "English", "ar" to "العربية").forEach { (k, n) ->
                        FilterChip(lang == k, { if (lang != k) { lang = k; S.setLang(ctx, k); (ctx as? Activity)?.recreate() } }, { Text(n) })
                    }
                }
            }
        }
        item {
            val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
                if (uri != null) {
                    val ok = try { ctx.contentResolver.openOutputStream(uri)?.use { it.write(Backup.export(ctx).toByteArray()) }; true } catch (e: Exception) { false }
                    android.widget.Toast.makeText(ctx, if (ok) R.string.backup_done else R.string.backup_failed, android.widget.Toast.LENGTH_SHORT).show()
                }
            }
            val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                if (uri != null) {
                    val n = try { Backup.restore(ctx, ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: "") } catch (e: Exception) { -1 }
                    android.widget.Toast.makeText(ctx, if (n < 0) R.string.restore_failed else R.string.restore_done, android.widget.Toast.LENGTH_LONG).show()
                }
            }
            Section(stringResource(R.string.backup_title)) {
                Text(stringResource(R.string.backup_note), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    OutlinedButton(onClick = { saveLauncher.launch("a7-settings.json") }) { Text(stringResource(R.string.backup_save)) }
                    OutlinedButton(onClick = { openLauncher.launch(arrayOf("application/json", "text/plain")) }) { Text(stringResource(R.string.backup_restore)) }
                }
            }
        }
        item {
            Section(stringResource(R.string.theme)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    listOf("dark" to R.string.theme_dark, "light" to R.string.theme_light, "sys" to R.string.theme_sys).forEach { (k, n) ->
                        FilterChip(themeMode == k, { setTheme(k) }, { Text(stringResource(n)) })
                    }
                }
            }
        }
        item {
            Section(stringResource(R.string.look)) {
                Text(stringResource(R.string.accent), fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    listOf("green" to R.string.c_green, "gold" to R.string.c_gold, "blue" to R.string.c_blue, "red" to R.string.c_red, "violet" to R.string.c_violet).forEach { (k, n) ->
                        FilterChip(Look.accent == k, { Look.accent = k; S.setAccent(ctx, k) }, { Text(stringResource(n)) },
                            leadingIcon = { Box(Modifier.size(14.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Look.dark(k))) })
                    }
                }
                Text(stringResource(R.string.font_size), fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    listOf(0.9f to R.string.f_small, 1f to R.string.f_normal, 1.15f to R.string.f_large, 1.3f to R.string.f_xl).forEach { (v, n) ->
                        FilterChip(Look.font == v, { Look.font = v; S.setFont(ctx, v) }, { Text(stringResource(n)) })
                    }
                }
                var saver by remember { mutableStateOf(S.saver(ctx)) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.data_saver), Modifier.weight(1f))
                    Switch(saver, { saver = it; S.setSaver(ctx, it) })
                }
                Text(stringResource(R.string.data_saver_note), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                var noImg by remember { mutableStateOf(S.hideImages(ctx)) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.hide_images), Modifier.weight(1f))
                    Switch(noImg, { noImg = it; S.setHideImages(ctx, it) })
                }
            }
        }
        item {
            Section(stringResource(R.string.region)) {
                Button(onClick = {
                    if (ctx.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED) locate()
                    else locPerm.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                }) { Icon(Icons.Default.MyLocation, null); Spacer(Modifier.width(Space.sm)); Text(stringResource(R.string.use_location)) }
                Text(stringResource(R.string.location_note), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    S.regions.forEach { r ->
                        FilterChip(region == r.code, { S.applyRegion(ctx, r); region = r.code; tz = r.tz }, { Text(if (ar) r.ar else r.en) })
                    }
                }
                Text(stringResource(R.string.timezone), fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    zones.forEach { (k, n) -> FilterChip(tz == k, { tz = k; S.setTz(ctx, k) }, { Text(n) }) }
                }
            }
        }
        item {
            Section(stringResource(R.string.notifications)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.notifications), Modifier.weight(1f))
                    Switch(notif, { notif = it; S.setNotif(ctx, it) })
                }
                var alerts by remember { mutableStateOf(S.alerts(ctx)) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.alerts_toggle), Modifier.weight(1f))
                    Switch(alerts, { alerts = it; S.setAlerts(ctx, it); Alerts.schedule(ctx) })
                }
                Text(stringResource(R.string.alerts_note), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.auto_remind), Modifier.weight(1f))
                    Switch(autoFav, { autoFav = it; S.setAutoFav(ctx, it) })
                }
                Text(stringResource(R.string.lead_time), fontSize = 13.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    listOf(10, 15, 30, 60).forEach { m -> FilterChip(lead == m, { lead = m; S.setLead(ctx, m) }, { Text("$m " + stringResource(R.string.min)) }) }
                }
                Text(stringResource(R.string.tone), fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    FilterChip(tone.isBlank(), { S.setTone(ctx, ""); tone = ""; Reminders.ensureChannel(ctx) }, { Text(stringResource(R.string.tone_default)) })
                    FilterChip(tone.isNotBlank(), {
                        val i = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
                        picker.launch(i)
                    }, { Text(stringResource(R.string.tone_pick)) })
                    AssistChip(onClick = { Reminders.show(ctx, 7, "A7 SPORTS") }, label = { Text(stringResource(R.string.tone_test)) })
                }
            }
        }
        item {
            Section(stringResource(R.string.general)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.intro_sound), Modifier.weight(1f))
                    Switch(sound, { sound = it; S.setIntroSound(ctx, it) })
                }
                OutlinedButton(onClick = { Net.clear(); NewsStore.items = null; cleared = true }) { Text(stringResource(R.string.clear_cache)) }
                if (cleared) Text(stringResource(R.string.cache_cleared), fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                OutlinedButton(onClick = {
                    val log = CrashLog.read(ctx)
                    if (log.isBlank()) crashNote = true
                    else ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, log), null))
                }) { Text(stringResource(R.string.crash_share)) }
                if (crashNote) Text(stringResource(R.string.crash_none), fontSize = 12.sp)
                OutlinedButton(onClick = {
                    updState = 1
                    scope.launch {
                        try {
                            val t = withContext(Dispatchers.IO) { Updates.newerTag(ctx) }
                            updTag = t ?: ""; updState = if (t != null) 2 else 3
                        } catch (e: Exception) { updState = 4 }
                    }
                }) { Text(stringResource(R.string.update_check)) }
                when (updState) {
                    1 -> Text(stringResource(R.string.update_checking), fontSize = 12.sp)
                    2 -> Column {
                        Text(stringResource(R.string.update_found) + " " + updTag, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        TextButton(onClick = { openLink(ctx, Updates.RELEASES_PAGE) }) { Text(stringResource(R.string.update_open)) }
                    }
                    3 -> Text(stringResource(R.string.update_none), fontSize = 12.sp)
                    4 -> Text(stringResource(R.string.update_fail), fontSize = 12.sp)
                }
            }
        }
        item {
            Section(stringResource(R.string.home_leagues)) {
                Text(stringResource(R.string.home_leagues_note), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    homeLeagueList.forEach { (code, en, arName) ->
                        FilterChip(code !in hiddenSet, { S.setLeagueShown(ctx, code, code in hiddenSet); hiddenSet = S.hiddenLeagues(ctx) }, { Text(if (ar) arName else en, maxLines = 1) })
                    }
                }
            }
        }
        item {
            Section(stringResource(R.string.news_feed_label)) {
                OutlinedTextField(feed, { feed = it; feedBad = false }, label = { Text(stringResource(R.string.feed_hint)) }, singleLine = true, isError = feedBad, modifier = Modifier.fillMaxWidth())
                if (feedBad) Text(stringResource(R.string.feed_bad), fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                Text(stringResource(R.string.feed_note), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = {
                    if (S.setFeedUrl(ctx, feed)) {
                        feed = S.feedUrl(ctx)
                        NewsStore.custom = feed.takeIf { it.isNotBlank() }?.let { Feed(ctx.getString(R.string.custom_feed_name), it, false) }
                        scope.launch { NewsStore.refresh(true) }
                    } else feedBad = true
                }) { Text(stringResource(R.string.save)) }
            }
        }
        item {
            Section(stringResource(R.string.data)) {
                OutlinedTextField(key, { key = it; S.setKey(ctx, it); Tsdb.key = it.trim().ifBlank { "123" } }, label = { Text(stringResource(R.string.key_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(stringResource(R.string.key_note), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                var fdkey by remember { mutableStateOf(S.fdKey(ctx)) }
                OutlinedTextField(fdkey, { fdkey = it; S.setFdKey(ctx, it); Fd.resolve(ctx) }, label = { Text(stringResource(R.string.fd_key_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(stringResource(R.string.fd_key_note), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun LiveBar(onClick: () -> Unit) {
    val live = Store.all().filter { isLive(it) }
    if (live.isEmpty()) return
    val ar = isArabic()
    val a = if (reducedMotion()) 0.9f else rememberInfiniteTransition(label = "lb").animateFloat(0.3f, 1f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "lba").value
    val m = live.first()
    Row(Modifier.fillMaxWidth().padding(horizontal = Space.md, vertical = 2.dp).clip(RoundedCornerShape(12.dp))
        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)).clickable(onClick = onClick).padding(horizontal = Space.md, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).clip(androidx.compose.foundation.shape.CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = a)))
        Spacer(Modifier.width(Space.sm))
        Text(stringResource(R.string.status_live) + "  ${Names.team(m.home, ar)} ${m.homeScore ?: 0} - ${m.awayScore ?: 0} ${Names.team(m.away, ar)}", Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        if (live.size > 1) Text("+${live.size - 1}", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
    }
}

/** Which team page is open. A tap in a table sets it; the app shell reads it and opens the page. */
object TeamOpen { var name by mutableStateOf<String?>(null) }

@Composable
private fun TeamRow(m: Match, ar: Boolean) {
    val ctx = LocalContext.current
    Row(Modifier.fillMaxWidth().padding(vertical = Space.sm), verticalAlignment = Alignment.CenterVertically) {
        Text(S.df(ctx, "dd/MM").format(m.kickoff), fontSize = 11.sp, modifier = Modifier.width(46.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            if (m.homeScore != null && m.awayScore != null) "${m.homeScore} - ${m.awayScore}" else S.df(ctx, "HH:mm").format(m.kickoff),
            fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(50.dp))
        Column(Modifier.weight(1f)) {
            Text(Names.team(m.home, ar), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
            Text(Names.team(m.away, ar), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
        }
        Text(compLabel(m, ar), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
}

/**
 * A team's page, built only from matches already on the phone: no network call, so it opens instantly and
 * works offline. When the phone has not seen that team's matches, the list says so instead of going blank.
 */
@Composable
fun TeamScreen(name: String) {
    val ar = isArabic()
    val all = Store.all()
    val key = Names.norm(name)
    val mine = all.filter { Names.norm(it.home) == key || Names.norm(it.away) == key }
    val now = Date()
    val next = mine.filter { !it.kickoff.before(now) }.sortedBy { it.kickoff }.take(12)
    val past = mine.filter { it.kickoff.before(now) }.sortedByDescending { it.kickoff }.take(12)
    LazyColumn(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
        item { Text(Names.team(name, ar), fontSize = 20.sp, fontWeight = FontWeight.Bold) }
        item { Text(stringResource(R.string.team_cached), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = Space.sm)) }
        item { Text(stringResource(R.string.team_next), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = Space.sm)) }
        if (next.isEmpty()) item { Text(stringResource(R.string.team_none), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        else items(next) { m -> TeamRow(m, ar) }
        item { Text(stringResource(R.string.team_past), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = Space.sm)) }
        if (past.isEmpty()) item { Text(stringResource(R.string.team_none), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        else items(past) { m -> TeamRow(m, ar) }
    }
}
