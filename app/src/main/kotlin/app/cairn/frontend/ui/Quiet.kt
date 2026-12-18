package app.cairn.frontend.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.cairn.frontend.AppData
import app.cairn.frontend.AppViewModel
import app.cairn.frontend.Catalog
import app.cairn.frontend.Dlg
import app.cairn.frontend.GameEntry
import app.cairn.frontend.Pad
import app.cairn.frontend.Screen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// The quiet home: one platform per page. L2 and R2 (or a swipe, or the arrows) move between platforms.

/** Plain line icons without a background. kind: search, apps, settings, left, right. */
@Composable
fun GhostIcon(kind: String, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = LocalPal.current.sub
    FocusBox(onClick, modifier.size(44.dp).semantics { contentDescription = label }, CircleShape) {
        Canvas(Modifier.size(24.dp).align(Alignment.Center)) {
            val k = size.width / 24f
            val st = Stroke(width = 1.8f * k, cap = StrokeCap.Round, join = StrokeJoin.Round)
            fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
                drawLine(c, Offset(x1 * k, y1 * k), Offset(x2 * k, y2 * k), strokeWidth = st.width, cap = StrokeCap.Round)
            when (kind) {
                "search" -> {
                    drawCircle(c, radius = 7f * k, center = Offset(11f * k, 11f * k), style = st)
                    line(16f, 16f, 20f, 20f)
                }
                "apps" -> for ((x, y) in listOf(4f to 4f, 13.5f to 4f, 4f to 13.5f, 13.5f to 13.5f)) {
                    drawRoundRect(c, topLeft = Offset(x * k, y * k), size = Size(6.5f * k, 6.5f * k), cornerRadius = CornerRadius(1.6f * k), style = st)
                }
                "settings" -> {
                    line(4f, 7f, 13f, 7f); line(17f, 7f, 20f, 7f)
                    drawCircle(c, radius = 2f * k, center = Offset(15f * k, 7f * k), style = st)
                    line(4f, 17f, 7f, 17f); line(11f, 17f, 20f, 17f)
                    drawCircle(c, radius = 2f * k, center = Offset(9f * k, 17f * k), style = st)
                }
                "left", "right" -> {
                    val a = if (kind == "left") 15f else 9f
                    val b = if (kind == "left") 9f else 15f
                    val path = Path().apply { moveTo(a * k, 6f * k); lineTo(b * k, 12f * k); lineTo(a * k, 18f * k) }
                    drawPath(path, c, style = st)
                }
            }
        }
    }
}

@Composable
private fun PlayDot(onClick: () -> Unit) {
    val p = LocalPal.current
    FocusBox(onClick, Modifier.size(40.dp).semantics { contentDescription = "Play" }, CircleShape, background = p.accent) {
        Canvas(Modifier.size(16.dp).align(Alignment.Center)) {
            val k = size.width / 16f
            val path = Path().apply { moveTo(3f * k, 1f * k); lineTo(14.5f * k, 8f * k); lineTo(3f * k, 15f * k); close() }
            drawPath(path, p.onAccent)
        }
    }
}

@Composable
private fun PlatformDots(n: Int, at: Int) {
    val p = LocalPal.current
    if (n > 14) {
        SubLabel((at + 1).toString() + " / " + n, size = 12, maxLines = 1)
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 0 until n) {
            Box(
                Modifier.height(6.dp).width(if (i == at) 18.dp else 6.dp).clip(RoundedCornerShape(3.dp))
                    .background(if (i == at) p.accent else p.text.copy(alpha = 0.18f)),
            )
        }
    }
}

private fun ago(ms: Long): String {
    val s = (System.currentTimeMillis() - ms) / 1000
    return when {
        s < 60 -> "just now"
        s < 3600 -> (s / 60).toString() + " min ago"
        s < 86400 -> (s / 3600).toString() + " h ago"
        s < 86400 * 14 -> (s / 86400).toString() + " d ago"
        else -> java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date(ms))
    }
}

/** The cover of the game in focus, its title and one quiet line of details. */
@Composable
private fun FocusedGame(vm: AppViewModel, d: AppData, g: GameEntry?, ratio: String, coverH: Dp, center: Boolean) {
    if (g == null) return
    val m = d.meta[g.id]
    val h = if (ratioValue(ratio) > 1f) coverH * 0.62f else coverH
    val cover = remember(g.id, m?.cover) { vm.coverOf(g) }
    val parts = buildList {
        add(if ((m?.lastPlayed ?: 0L) > 0) "Played " + ago(m!!.lastPlayed) else "Not played yet")
        if (g.discs > 1) add(g.discs.toString() + " discs")
        vm.emulatorFor(g)?.let { add(it.name) }
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (center) Alignment.CenterHorizontally else Alignment.Start) {
        CoverArt(cover, g.title, ratio, Modifier.height(h))
        Spacer(Modifier.height(10.dp))
        Label((if (m?.favorite == true) "★ " else "") + g.title, size = 18, weight = FontWeight.Medium, maxLines = 2)
        Spacer(Modifier.height(3.dp))
        SubLabel(parts.joinToString("  ·  "), size = 13, maxLines = 2)
    }
}

@Composable
fun GamesScreen(vm: AppViewModel, s: Screen.Games) {
    if (s.systemId.startsWith("__") || s.hidden) ClassicGamesScreen(vm, s) else QuietGames(vm, s)
}

@Composable
private fun QuietGames(vm: AppViewModel, s: Screen.Games) {
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    val compact = LocalCompact.current
    val sys = vm.systemCfg(s.systemId)
    if (sys == null) {
        LaunchedEffect(Unit) { vm.goHome() }
        return
    }
    val games = remember(d, s) { vm.gamesOf(s.systemId, false) }
    val ids = d.systems.map { it.id }
    val at = ids.indexOf(sys.id)
    val n = ids.size
    val ratio = sys.artRatio
    val reqs = remember { HashMap<Int, FocusRequester>() }
    val listState = rememberLazyListState()
    var fi by remember { mutableStateOf(0) }
    val fr = rememberAutoFocus()
    val scope = rememberCoroutineScope()
    val cur = games.getOrNull(fi.coerceIn(0, (games.size - 1).coerceAtLeast(0)))

    suspend fun focusIdx(i: Int) {
        if (i !in games.indices) return
        fi = i
        listState.scrollToItem(i)
        delay(90)
        runCatching { reqs[i]?.requestFocus() }
    }

    // start on the game that was played last, otherwise on the first one
    LaunchedEffect(sys.id) {
        if (games.isNotEmpty()) {
            val last = if (d.settings.returnToGame) games.indexOfFirst { it.id == d.settings.lastGameId } else -1
            focusIdx(if (last > 0) last else 0)
        }
    }

    PadEffect(vm) { pad ->
        when (pad) {
            Pad.L2 -> vm.cyclePlatform(sys.id, -1)
            Pad.R2 -> vm.cyclePlatform(sys.id, 1)
            Pad.X -> cur?.let { vm.dialog = Dlg.GameMenu(it) }
            Pad.Y -> cur?.let { vm.toggleFavorite(it) }
            Pad.SELECT -> vm.open(Screen.Search)
            Pad.START -> vm.open(Screen.Settings)
            Pad.L1, Pad.R1 -> {
                if (games.isNotEmpty() && d.settings.sort == 0) {
                    val letters = games.map { it.title.take(1).uppercase() }
                    val c = letters.getOrElse(fi) { "" }
                    val idx = if (pad == Pad.R1) {
                        letters.indexOfFirst { it > c }
                    } else {
                        val prev = letters.filter { it < c }.lastOrNull()
                        if (prev == null) 0 else letters.indexOfFirst { it == prev }
                    }
                    if (idx >= 0) scope.launch { focusIdx(idx) }
                }
            }
        }
    }

    val openPicker = { vm.open(Screen.Platforms) }
    val openSettings = { vm.open(Screen.SystemEdit(sys.id)) }

    @Composable
    fun TopBar() {
        Row(
            Modifier.fillMaxWidth().height(60.dp).padding(start = sidePad(), end = sidePad() - 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Mark(24.dp)
            Spacer(Modifier.weight(1f))
            GhostIcon("search", "Search", { vm.open(Screen.Search) })
            GhostIcon("apps", "Apps", { vm.open(Screen.Apps) })
            GhostIcon("settings", "Settings", { vm.open(Screen.Settings) })
        }
    }

    @Composable
    fun Header() {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (n > 1) GhostIcon("left", "Previous platform", { vm.cyclePlatform(sys.id, -1) }) else Spacer(Modifier.size(44.dp))
                FocusBox(openPicker, Modifier.weight(1f), RoundedCornerShape(14.dp), onLongClick = openSettings) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Label(sys.name, size = 20, weight = FontWeight.Medium)
                        SubLabel(games.size.toString() + " games", size = 13, maxLines = 1)
                    }
                }
                if (n > 1) GhostIcon("right", "Next platform", { vm.cyclePlatform(sys.id, 1) }) else Spacer(Modifier.size(44.dp))
            }
            if (n > 1) {
                Spacer(Modifier.height(8.dp))
                PlatformDots(n, at)
            }
        }
    }

    @Composable
    fun GameList(modifier: Modifier) {
        if (games.isEmpty()) {
            Box(modifier) {
                EmptyState("No games found", "Check that the folder is right and that the file types match, then scan again.") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CButton("Platform settings", openSettings, Modifier.focusRequester(fr), primary = true)
                        CButton("Scan again", { vm.rescan() })
                    }
                }
            }
            return
        }
        LazyColumn(
            modifier, state = listState,
            contentPadding = PaddingValues(horizontal = if (compact) 12.dp else 0.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            itemsIndexed(games, key = { _, g -> g.id }) { i, g ->
                val m = d.meta[g.id]
                val req = reqs.getOrPut(i) { FocusRequester() }
                val sel = i == fi
                FocusBox(
                    { if (sel) vm.play(g) else { fi = i; runCatching { req.requestFocus() } } },
                    Modifier.fillMaxWidth().heightIn(min = 52.dp).focusRequester(req),
                    RoundedCornerShape(16.dp),
                    background = if (sel) p.text.copy(alpha = 0.06f) else null,
                    onFocus = { fi = i }, onLongClick = { vm.dialog = Dlg.GameMenu(g) },
                ) {
                    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = if (sel) 6.dp else 16.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Label(
                            (if (m?.favorite == true) "★ " else "") + g.title, Modifier.weight(1f), 17,
                            color = if (sel) p.text else p.text.copy(alpha = 0.78f), weight = if (sel) FontWeight.Medium else FontWeight.Normal,
                        )
                        if (sel) PlayDot { vm.play(g) }
                    }
                }
            }
            if (sys.id == "pc") item {
                FocusBox({ vm.dialog = Dlg.AddPcGame }, Modifier.fillMaxWidth().heightIn(min = 48.dp), RoundedCornerShape(16.dp)) {
                    Label("Add game", Modifier.padding(horizontal = 16.dp, vertical = 12.dp), 15, p.sub)
                }
            }
            item {
                FocusBox(openSettings, Modifier.fillMaxWidth().heightIn(min = 48.dp), RoundedCornerShape(16.dp)) {
                    Label("Platform settings", Modifier.padding(horizontal = 16.dp, vertical = 12.dp), 15, p.sub)
                }
            }
        }
    }

    Column(
        Modifier.fillMaxSize().pointerInput(sys.id) {
            var total = 0f
            detectHorizontalDragGestures(
                onDragStart = { total = 0f },
                onDragCancel = { total = 0f },
                onDragEnd = {
                    if (total > 140f) vm.cyclePlatform(sys.id, -1) else if (total < -140f) vm.cyclePlatform(sys.id, 1)
                    total = 0f
                },
            ) { _, amount -> total += amount }
        },
    ) {
        TopBar()
        if (compact) {
            Column(Modifier.padding(horizontal = 14.dp)) { Header() }
            Spacer(Modifier.height(18.dp))
            Column(Modifier.padding(horizontal = 28.dp)) { FocusedGame(vm, d, cur, ratio, 168.dp, true) }
            Spacer(Modifier.height(14.dp))
            GameList(Modifier.weight(1f).fillMaxWidth())
        } else {
            Row(Modifier.weight(1f).fillMaxWidth().padding(horizontal = sidePad()), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                BoxWithConstraints(Modifier.width(260.dp).fillMaxHeight()) {
                    val coverH = (maxHeight - 190.dp).coerceIn(70.dp, 170.dp)
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                        Header()
                        Column(Modifier.padding(bottom = 6.dp)) { FocusedGame(vm, d, cur, ratio, coverH, false) }
                    }
                }
                GameList(Modifier.weight(1f).fillMaxHeight())
            }
            HintBar(
                listOf("A" to "Play", "X" to "Options", "Y" to "Favorite", "L2/R2" to "Platform", "L1/R1" to "A–Z", "Select" to "Search"),
                inert = setOf("X", "Y"),
            )
        }
    }
}

// ======================= Platform list =======================

@Composable
fun PlatformsScreen(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    val fr = rememberAutoFocus()
    val shown = (vm.stack.getOrNull(vm.stack.size - 2) as? Screen.Games)?.systemId
    val fav = remember(d.games, d.meta) { vm.favorites() }
    val rec = remember(d.games, d.meta) { vm.recent() }
    val last = d.settings.lastGameId?.let { id -> vm.allVisible().find { it.id == id } }

    Frame("Platforms", listOf("A" to "Open", "B" to "Back", "Hold A" to "Platform settings")) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = sidePad() - 4.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (last != null) item {
                FocusBox({ vm.play(last) }, Modifier.fillMaxWidth().heightIn(min = 60.dp), RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                        SubLabel("Continue", size = 13, maxLines = 1)
                        Label(last.title, size = 19, weight = FontWeight.Medium)
                    }
                }
            }
            itemsIndexed(d.systems, key = { _, s -> s.id }) { i, s ->
                val emu = Catalog.all(d).find { it.id == s.emulatorId }
                val count = d.games[s.id].orEmpty().count { d.meta[it.id]?.hidden != true }
                val here = s.id == shown
                val req = if (here || (shown == null && i == 0)) Modifier.focusRequester(fr) else Modifier
                FocusBox(
                    { vm.showPlatform(s.id) }, req.fillMaxWidth().heightIn(min = 64.dp), RoundedCornerShape(18.dp),
                    background = if (here) p.text.copy(alpha = 0.06f) else null,
                    onLongClick = { vm.open(Screen.SystemEdit(s.id)) },
                ) {
                    Row(Modifier.padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(if (here) p.accent else Color.Transparent))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Label(s.name, size = 20, weight = if (here) FontWeight.Medium else FontWeight.Normal)
                            SubLabel(count.toString() + " games  ·  " + (emu?.name ?: "No emulator"), size = 13, maxLines = 1)
                        }
                        if (emu == null || !vm.isInstalled(emu)) { Spacer(Modifier.width(10.dp)); Pill("Emulator missing", false) }
                    }
                }
            }
            if (fav.isNotEmpty()) item { ExtraRow("Favorites", fav.size) { vm.open(Screen.Games("__fav")) } }
            if (rec.isNotEmpty()) item { ExtraRow("Recent", rec.size) { vm.open(Screen.Games("__recent")) } }
            item {
                FocusBox({ vm.dialog = Dlg.AddSystem }, Modifier.fillMaxWidth().heightIn(min = 56.dp), RoundedCornerShape(18.dp)) {
                    Label("Add platform", Modifier.padding(horizontal = 36.dp, vertical = 14.dp), 17, p.sub)
                }
            }
        }
    }
}

@Composable
private fun ExtraRow(title: String, count: Int, onClick: () -> Unit) {
    val p = LocalPal.current
    FocusBox(onClick, Modifier.fillMaxWidth().heightIn(min = 56.dp), RoundedCornerShape(18.dp)) {
        Row(Modifier.padding(horizontal = 36.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Label(title, Modifier.weight(1f), 17, p.sub)
            SubLabel(count.toString(), size = 13, maxLines = 1)
        }
    }
}
