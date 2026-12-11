package com.a7.sports

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.decode.SvgDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin

// Colours, type and spacing come from Theme.kt; this file only builds the app shell.

object Img {
    lateinit var loader: ImageLoader

    /** Crests and news thumbnails are small, so the caches are capped: 10% of memory and 48 MB on disk. */
    fun init(c: Context) {
        loader = ImageLoader.Builder(c)
            .components { add(SvgDecoder.Factory()) }
            .memoryCache { MemoryCache.Builder(c).maxSizePercent(0.10).build() }
            .diskCache { DiskCache.Builder().directory(c.cacheDir.resolve("images")).maxSizeBytes(48L * 1024 * 1024).build() }
            .crossfade(true)
            .build()
    }
}

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(b: Context) { super.attachBaseContext(S.wrap(b)) }
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        CrashLog.install(applicationContext)
        Net.init(applicationContext)
        Fd.resolve(applicationContext)
        Broadcast.load(applicationContext)
        Img.init(applicationContext)
        if (s == null) S.bumpOpens(this)
        Reminders.ensureChannel(this)
        S.key(this).takeIf { it.isNotBlank() }?.let { Tsdb.key = it }
        Alerts.schedule(this)
        Look.accent = S.accent(this); Look.font = S.font(this)
        Store.loadCached()
        S.feedUrl(this).takeIf { it.isNotBlank() }?.let { NewsStore.custom = Feed(getString(R.string.custom_feed_name), it, false) }
        setContent {
            val ctx = LocalContext.current
            var mode by remember { mutableStateOf(S.theme(ctx)) }
            val dark = when (mode) { "light" -> false; "dark" -> true; else -> isSystemInDarkTheme() }
            var intro by rememberSaveable { mutableStateOf(true) }
            var tour by rememberSaveable { mutableStateOf(!S.tourDone(ctx)) }
            val scheme = if (dark) darkScheme(Look.accent) else lightScheme(Look.accent)
            MaterialTheme(colorScheme = scheme, typography = A7Type) {
                // Text and icons outside a Material surface default to black; set them explicitly so dark mode stays readable.
                val dn = LocalDensity.current
                CompositionLocalProvider(LocalContentColor provides scheme.onBackground, LocalDensity provides Density(dn.density, dn.fontScale * Look.font)) {
                    AppBackground(dark) {
                        Box(Modifier.fillMaxSize()) {
                            if (intro) Intro { intro = false } else if (tour) TourScreen { tour = false } else App(mode) { mode = it; S.setTheme(ctx, it) }
                            // Any screen can open a page here. The reader sits above the app, so the screen under it keeps its place.
                            if (Reader.url != null) ReaderScreen(onClose = { Reader.close() })
                        }
                    }
                }
            }
        }
    }
}

/** Finds the nearest supported region from the last known (coarse) location. No data leaves the phone. */
fun locateRegion(ctx: Context, onDone: (Region) -> Unit) {
    try {
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val last = listOf("network", "gps", "passive").mapNotNull { p -> try { lm.getLastKnownLocation(p) } catch (e: Exception) { null } }.maxByOrNull { it.time }
        if (last != null) { onDone(S.nearest(last.latitude, last.longitude)); return }
        lm.requestSingleUpdate(LocationManager.NETWORK_PROVIDER, object : LocationListener {
            override fun onLocationChanged(l: Location) { onDone(S.nearest(l.latitude, l.longitude)) }
            override fun onProviderEnabled(p: String) {}
            override fun onProviderDisabled(p: String) {}
            @Deprecated("old api") override fun onStatusChanged(p: String?, s: Int, b: Bundle?) {}
        }, Looper.getMainLooper())
    } catch (e: Exception) { }
}

@Composable
fun AppBackground(dark: Boolean, content: @Composable () -> Unit) {
    val top = if (dark) Color(0xFF04070F) else Color(0xFFF7FAFF)
    val bottom = if (dark) Color(0xFF0B1630) else Color(0xFFDDE7F5)
    val glowA = if (dark) Neon.copy(alpha = 0.16f) else Color(0xFF00985F).copy(alpha = 0.10f)
    val glowB = if (dark) Cyan.copy(alpha = 0.14f) else Color(0xFF0891B2).copy(alpha = 0.08f)
    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .drawBehind {
                drawCircle(Brush.radialGradient(listOf(glowA, Color.Transparent), center = Offset(size.width * 0.95f, size.height * 0.05f), radius = size.width * 0.9f),
                    radius = size.width * 0.9f, center = Offset(size.width * 0.95f, size.height * 0.05f))
                drawCircle(Brush.radialGradient(listOf(glowB, Color.Transparent), center = Offset(size.width * 0.05f, size.height * 0.95f), radius = size.width * 0.9f),
                    radius = size.width * 0.9f, center = Offset(size.width * 0.05f, size.height * 0.95f))
                val lc = if (dark) Color.White.copy(alpha = 0.035f) else Color.Black.copy(alpha = 0.035f)
                for (i in 0..6) {
                    val x = size.width * (i / 6f)
                    drawLine(lc, Offset(x, 0f), Offset(x - size.width * 0.5f, size.height), strokeWidth = 28f)
                }
            }
    ) { content() }
}

private val introLogos = listOf("PL", "CL", "PD", "SA", "BL1", "FL1", "DED", "PPL", "EC").map { "https://crests.football-data.org/$it.png" } +
    "https://r2.thesportsdb.com/images/media/league/badge/v0iz601786057987.png"

@Composable
fun Intro(onDone: () -> Unit) {
    val ctx = LocalContext.current
    val prog = remember { Animatable(0f) }
    val reveal = remember { Animatable(0f) }
    var done by remember { mutableStateOf(false) }
    fun finish() { if (!done) { done = true; onDone() } }
    DisposableEffect(Unit) {
        var mp: MediaPlayer? = null
        if (S.introSound(ctx)) {
            try { mp = MediaPlayer.create(ctx, R.raw.a7_intro)?.apply { setVolume(0.85f, 0.85f); start() } } catch (e: Exception) { }
        }
        onDispose { try { mp?.stop() } catch (e: Exception) { }; try { mp?.release() } catch (e: Exception) { } }
    }
    // Reduced motion: the intro still shows, it just does not move. Same for the pulse and the ring.
    val calm = reducedMotion()
    LaunchedEffect(Unit) {
        if (calm) { prog.snapTo(1f); reveal.snapTo(1f) } else {
            prog.animateTo(1f, tween(1600, easing = FastOutSlowInEasing))
            reveal.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        }
        delay(4600)
        finish()
    }
    val pulse = if (calm) 0.8f else rememberInfiniteTransition(label = "p").animateFloat(0.35f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulse").value
    val spin = if (calm) 0f else rememberInfiniteTransition(label = "s").animateFloat(0f, 360f, infiniteRepeatable(tween(24000, easing = LinearEasing)), label = "spin").value
    val dens = LocalDensity.current
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF02040A), Color(0xFF0A1530), Color(0xFF02040A))))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { finish() }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            for (i in 0..4) {
                drawLine(Neon.copy(alpha = 0.10f * prog.value), Offset(size.width * (0.28f * i), 0f), Offset(size.width * (0.45f + 0.28f * i), size.height), strokeWidth = 46f)
            }
            val c = Offset(size.width / 2, size.height * 0.40f)
            drawCircle(Cyan.copy(alpha = 0.55f), radius = size.width * 0.40f * prog.value, center = c, style = Stroke(width = 4f))
            drawCircle(Neon.copy(alpha = 0.30f), radius = size.width * 0.52f * prog.value, center = c, style = Stroke(width = 2f))
            drawLine(Neon.copy(alpha = 0.35f), Offset(size.width * (0.5f - 0.5f * prog.value), c.y), Offset(size.width * (0.5f + 0.5f * prog.value), c.y), strokeWidth = 3f)
            drawCircle(Neon.copy(alpha = 0.16f * prog.value), radius = size.width * 0.20f, center = c)
        }
        // league logos orbiting inside the circle
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wPx = with(dens) { maxWidth.toPx() }; val hPx = with(dens) { maxHeight.toPx() }
            val cx = wPx / 2; val cy = hPx * 0.40f
            val rad = wPx * 0.40f * prog.value
            val chip = 44.dp; val chipPx = with(dens) { chip.toPx() }
            introLogos.forEachIndexed { i, url ->
                val ang = Math.toRadians((spin + i * 360.0 / introLogos.size))
                val x = cx + rad * cos(ang).toFloat() - chipPx / 2
                val y = cy + rad * sin(ang).toFloat() - chipPx / 2
                Box(
                    Modifier.offset { IntOffset(x.toInt(), y.toInt()) }.size(chip).graphicsLayer { alpha = prog.value }
                        .clip(CircleShape).background(Color.White.copy(alpha = 0.94f)).padding(7.dp),
                    contentAlignment = Alignment.Center
                ) { Crest(url, 30) }
            }
        }
        Column(Modifier.align(Alignment.Center).offset(y = (-60).dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("A7", fontSize = 96.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic, color = Color.White,
                modifier = Modifier.graphicsLayer { val s = 0.6f + 0.4f * reveal.value; scaleX = s; scaleY = s; alpha = reveal.value })
            Text("SPORTS", fontSize = 26.sp, fontWeight = FontWeight.Black, letterSpacing = 12.sp, color = Neon,
                modifier = Modifier.graphicsLayer { alpha = reveal.value; translationY = (1f - reveal.value) * 40f })
        }
        Text(stringResource(R.string.tagline), Modifier.align(Alignment.BottomCenter).padding(bottom = 120.dp), fontSize = 12.sp, letterSpacing = 3.sp, color = Color.White.copy(alpha = 0.75f * reveal.value))
        Text(stringResource(R.string.tap_start), Modifier.align(Alignment.BottomCenter).padding(bottom = 64.dp), color = Color.White.copy(alpha = pulse * reveal.value),
            fontSize = 14.sp, letterSpacing = 4.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Logo(onClick: () -> Unit = {}) {
    val desc = stringResource(R.string.logo_desc)
    Row(Modifier.clickable(onClick = onClick).semantics { contentDescription = desc }, verticalAlignment = Alignment.CenterVertically) {
        Text("A7", fontSize = 24.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(Space.xs))
        Text("SPORTS", fontSize = 24.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onBackground)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FirstRunDialog(matches: List<Match>, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val ar = isArabic()
    val teams = remember(matches) {
        matches.flatMap { listOf(Pair(it.homeId, it.home), Pair(it.awayId, it.away)) }.filter { it.first != 0 }
            .distinctBy { it.first }.sortedBy { Names.team(it.second, ar) }.take(60)
    }
    var picked by remember { mutableStateOf(Favs.get(ctx)) }
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text(stringResource(R.string.first_title)) },
        text = {
            Column {
                Text(stringResource(R.string.first_text), fontSize = 13.sp)
                Spacer(Modifier.height(Space.sm))
                Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                        teams.forEach { (id, name) ->
                            FilterChip(id in picked, { picked = Favs.toggle(ctx, id, name) }, { Text(Names.team(name, ar), maxLines = 1) })
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDone) { Text(stringResource(R.string.done)) } },
        dismissButton = { TextButton(onClick = onDone) { Text(stringResource(R.string.skip)) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(themeMode: String, setTheme: (String) -> Unit) {
    val ctx = LocalContext.current
    var tab by remember { mutableIntStateOf(startTab(S.lastTab(ctx), 5)) }
    var sub by remember { mutableStateOf<String?>(null) }
    val locPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) locateRegion(ctx) { S.applyRegion(ctx, it) }
    }
    fun askGps() { if (!S.gpsAsked(ctx)) { S.setGpsAsked(ctx); locPerm.launch(Manifest.permission.ACCESS_COARSE_LOCATION) } }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { askGps() }
    var showPerm by remember { mutableStateOf(false) }
    var firstOpen by remember { mutableStateOf(!S.firstRunDone(ctx)) }
    var rateOpen by remember { mutableStateOf(!S.rated(ctx) && S.opens(ctx) >= 10) }
    var updTag by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { Maps365.load(ctx) }
    LaunchedEffect(Unit) {
        // trim the cache once per launch so a long-lived install cannot fill the phone
        withContext(Dispatchers.IO) { try { Net.trim() } catch (e: Exception) { } }
        if (Build.VERSION.SDK_INT >= 33) { if (S.permExplained(ctx)) perm.launch(Manifest.permission.POST_NOTIFICATIONS) else showPerm = true }
        else askGps()
        if (ctx.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) locateRegion(ctx) { S.applyRegion(ctx, it) }
    }
    LaunchedEffect(Unit) {
        updTag = withContext(Dispatchers.IO) { try { Updates.newerTag(ctx) } catch (e: Exception) { null } }
    }
    // one shared refresh loop: cached data shows immediately, fresh data replaces it
    LaunchedEffect(Unit) {
        while (true) {
            Store.refresh()
            Favs.sync(ctx, Store.all())
            Tsdb.refresh(S.region(ctx))
            S365.refresh()
            Favs.sync(ctx, Store.all())
            NextMatchWidget.refresh(ctx)
            delay(if (S.saver(ctx)) 300_000L else 60_000L)
        }
    }
    BackHandler(enabled = sub != null) { sub = null }
    if (showPerm) AlertDialog(
        onDismissRequest = { showPerm = false; S.setPermExplained(ctx); askGps() },
        title = { Text(stringResource(R.string.perm_title)) },
        text = { Text(stringResource(R.string.perm_text)) },
        confirmButton = { TextButton(onClick = { showPerm = false; S.setPermExplained(ctx); perm.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text(stringResource(R.string.notif_ok)) } },
        dismissButton = { TextButton(onClick = { showPerm = false; S.setPermExplained(ctx); askGps() }) { Text(stringResource(R.string.notif_later)) } }
    )
    val firstList = Store.all()
    if (firstOpen && !showPerm && firstList.isNotEmpty()) FirstRunDialog(firstList) { firstOpen = false; S.setFirstRunDone(ctx) }
    if (rateOpen && !showPerm && !firstOpen) AlertDialog(
        onDismissRequest = { rateOpen = false; S.setRated(ctx) },
        title = { Text(stringResource(R.string.rate_title)) },
        text = { Text(stringResource(R.string.rate_text)) },
        confirmButton = { TextButton(onClick = { rateOpen = false; S.setRated(ctx) }) { Text(stringResource(R.string.rate_yes)) } },
        dismissButton = { TextButton(onClick = { rateOpen = false; S.setRated(ctx) }) { Text(stringResource(R.string.rate_later)) } }
    )
    val updNow = updTag
    if (updNow != null && !showPerm && !firstOpen && !rateOpen) AlertDialog(
        onDismissRequest = { updTag = null },
        title = { Text(stringResource(R.string.update_title)) },
        text = { Text(stringResource(R.string.update_text) + " " + updNow) },
        confirmButton = { TextButton(onClick = { openLink(ctx, Updates.RELEASES_PAGE); updTag = null }) { Text(stringResource(R.string.update_btn)) } },
        dismissButton = { TextButton(onClick = { updTag = null }) { Text(stringResource(R.string.cancel)) } }
    )
    val bar = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
    val subTeam = sub?.takeIf { it.startsWith("team:") }?.removePrefix("team:")
    LaunchedEffect(TeamOpen.name) { val n = TeamOpen.name; if (n != null) { sub = "team:$n"; TeamOpen.name = null } }
    val title = if (subTeam != null) Names.team(subTeam, isArabic()) else when (sub) { "channels" -> stringResource(R.string.channels); "settings" -> stringResource(R.string.settings); "favs" -> stringResource(R.string.my_teams); "about" -> stringResource(R.string.about); "preds" -> stringResource(R.string.predictions); "saved" -> stringResource(R.string.saved_news); "fixtures" -> if (isArabic()) "\u0645\u0628\u0627\u0631\u064a\u0627\u062a \u0627\u0644\u0646\u0647\u0627\u0631\u062f\u0629" else "Today's fixtures"; else -> null }
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                title = { if (title != null) Text(title, fontWeight = FontWeight.Bold) else Logo { tab = 0; sub = null } },
                navigationIcon = { if (sub != null) IconButton(onClick = { sub = null }) { Icon(Icons.Default.ArrowBack, stringResource(R.string.back)) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = bar, contentColor = MaterialTheme.colorScheme.onSurface) {
                val items = listOf(
                    Triple(Icons.Default.Home, R.string.home, 0), Triple(Icons.Default.SportsSoccer, R.string.matches, 1),
                    Triple(Icons.Default.Leaderboard, R.string.tables, 2), Triple(Icons.Default.Newspaper, R.string.news, 3), Triple(Icons.Default.GridView, R.string.more, 4)
                )
                items.forEach { (ic, label, idx) ->
                    NavigationBarItem(tab == idx, { tab = idx; S.setLastTab(ctx, idx); sub = null }, { Icon(ic, null) }, label = { Text(stringResource(label), maxLines = 1, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimary, selectedTextColor = MaterialTheme.colorScheme.primary,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f), unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                            indicatorColor = MaterialTheme.colorScheme.primary))
                }
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad)) { LiveBar { tab = 1; sub = null }; Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) { Box(Modifier.widthIn(max = 720.dp).fillMaxSize()) {
            if (sub != null) when (sub) {
                "channels" -> ChannelsScreen(); "settings" -> SettingsScreen(themeMode, setTheme); "favs" -> FavsScreen(); "preds" -> PredsScreen(); "saved" -> SavedScreen(); "fixtures" -> Fixtures365Screen(); else -> if (subTeam != null) TeamScreen(subTeam) else AboutScreen()
            } else when (tab) {
                0 -> HomeScreen { tab = it }; 1 -> MatchesScreen(); 2 -> TablesScreen(); 3 -> NewsScreen(); else -> MoreScreen { sub = it }
            }
        } } }
    }
}
