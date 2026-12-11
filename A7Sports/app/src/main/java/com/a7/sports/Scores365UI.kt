package com.a7.sports

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.launch

@Composable
private fun t(ar: String, en: String) = if (isArabic()) ar else en

/** "مباشر الآن": the matches being played right now, with the score and the last scorer named. */
@Composable
fun Live365Section() {
    val live = S365.liveGames().take(3)
    if (live.isEmpty()) return
    var open by remember { mutableStateOf<GGame?>(null) }
    SectionTitle(t("مباشر الآن", "Live now"))
    live.forEach { g ->
        Card(Modifier.fillMaxWidth().clickable { open = g }, shape = RoundedCornerShape(16.dp), colors = glassCard(), border = cardBorder()) {
            Column(Modifier.padding(Space.lg)) {
                Text(g.comp, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(Space.sm))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(g.home, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                    Text("${g.hs ?: 0} - ${g.asc ?: 0}", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = MaterialTheme.colorScheme.primary)
                    Text(g.away, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.End)
                }
                val goal = S365.goals[g.id]?.lastOrNull()
                Spacer(Modifier.height(Space.xs))
                Text(
                    if (goal != null && goal.player.isNotBlank()) "⚽ ${goal.minute} ${goal.player}" else g.status,
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(Space.sm))
    }
    open?.let { TimelineDialog(it) { open = null } }
}

/** The flow of one match: goals, cards and substitutions in order, in Arabic. */
@Composable
fun TimelineDialog(g: GGame, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var events by remember { mutableStateOf<List<GEvent>?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(g.id) {
        val ev = try { S365.events(g.id) } catch (e: Exception) { null }
        if (ev == null) failed = true else events = ev
    }
    Dialog(onDismissRequest = onClose) {
        Card(shape = RoundedCornerShape(20.dp), colors = glassCard()) {
            Column(Modifier.padding(Space.lg)) {
                Text("${g.home} × ${g.away}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("${g.hs ?: 0} - ${g.asc ?: 0}   ${g.status}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(Space.md))
                val list = events
                when {
                    failed -> Text(t("الأحداث مش متاحة دلوقتي", "Match events are not available right now"), fontSize = 13.sp)
                    list == null -> Box(Modifier.fillMaxWidth().height(80.dp)) { CircularProgressIndicator(Modifier.align(Alignment.Center).size(22.dp)) }
                    list.isEmpty() -> Text(t("لسه مفيش أحداث في الماتش", "No events in this match yet"), fontSize = 13.sp)
                    else -> Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                        list.forEach { e -> EventRow(e) }
                    }
                }
                Spacer(Modifier.height(Space.md))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val deep = KoraIndex.linkFor(g.home, g.away)
                    // t() is composable, so the label is read before the click handler is built.
                    val koraLabel = t("كورة بلس", "Kora Plus")
                    TextButton(onClick = { Reader.open(deep ?: Maps365.koraFor("", g.comp), koraLabel) }) {
                        Text(if (deep != null) t("الماتش على كورة بلس", "This match on Kora Plus") else t("افتح على كورة بلس", "Open on Kora Plus"), fontSize = 13.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onClose) { Text(t("تمام", "Close")) }
                }
            }
        }
    }
}

@Composable
fun EventRow(e: GEvent) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(e.minute, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(42.dp))
        Text(if (e.kind == 1) "⚽" else if (e.kind == 2 || e.kind == 3 || e.kind == 4) "▮" else "⇄", fontSize = 13.sp)
        Spacer(Modifier.width(Space.sm))
        Column(Modifier.weight(1f)) {
            Text(e.player.ifBlank { e.label }, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(e.label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(if (e.home) t("صاحب الأرض", "home") else t("الضيف", "away"), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Today's fixtures from the same feed, in Arabic, including the Egyptian league the other source does not carry. */
@Composable
fun Fixtures365Screen() {
    var open by remember { mutableStateOf<GGame?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { if (S365.games.isEmpty()) S365.refresh() }
    LaunchedEffect(Unit) { KoraIndex.refresh() }
    val games = S365.games
    val byComp = games.groupBy { it.comp }
    if (games.isEmpty()) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                if (S365.loading) CircularProgressIndicator(Modifier.size(26.dp))
                else {
                    Text(t("مباريات النهاردة مش متاحة دلوقتي", "Today's fixtures are not available right now"), fontSize = 14.sp)
                    Spacer(Modifier.height(Space.sm))
                    TextButton(onClick = { scope.launch { S365.refresh(force = true) } }) { Text(t("حاول تاني", "Try again")) }
                }
            }
        }
        return
    }
    LazyColumn(contentPadding = PaddingValues(Space.md), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        byComp.forEach { (comp, list) ->
            item { SectionTitle(comp) }
            items(list, key = { "g${it.id}" }) { g ->
                Card(Modifier.fillMaxWidth().clickable { open = g }, shape = RoundedCornerShape(14.dp), colors = glassCard(), border = cardBorder()) {
                    Row(Modifier.padding(Space.md), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${g.home} × ${g.away}", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(g.status, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (g.started) Text("${g.hs ?: 0} - ${g.asc ?: 0}", fontWeight = FontWeight.Bold, fontSize = 16.sp,
                            color = if (g.live) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
    open?.let { TimelineDialog(it) { open = null } }
}
