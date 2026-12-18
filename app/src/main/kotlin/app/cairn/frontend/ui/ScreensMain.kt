package app.cairn.frontend.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cairn.frontend.AppViewModel
import app.cairn.frontend.Catalog
import app.cairn.frontend.Dlg
import app.cairn.frontend.GameEntry
import app.cairn.frontend.LaunchEngine
import app.cairn.frontend.LaunchKind
import app.cairn.frontend.LaunchSpec
import app.cairn.frontend.Pad
import app.cairn.frontend.Screen
import app.cairn.frontend.Scanner
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

// ======================= Platforms =======================

@Composable
fun PlatformsScreen(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    val fr = rememberAutoFocus()
    val grid = d.settings.platformGrid
    val fav = remember(d.games, d.meta) { vm.favorites() }
    val rec = remember(d.games, d.meta) { vm.recent() }

    data class Tile(val id: String, val name: String, val sub: String, val ok: Boolean?)
    val tiles = buildList {
        if (rec.isNotEmpty()) add(Tile("__recent", "Recent", rec.size.toString() + " games", null))
        if (fav.isNotEmpty()) add(Tile("__fav", "Favorites", fav.size.toString() + " games", null))
        d.systems.forEach { s ->
            val emu = Catalog.all(d).find { it.id == s.emulatorId }
            val n = d.games[s.id].orEmpty().count { d.meta[it.id]?.hidden != true }
            add(Tile(s.id, s.name, n.toString() + " games  ·  " + (emu?.name ?: "No emulator"), emu?.let { vm.isInstalled(it) }))
        }
    }

    fun openTile(t: Tile) = vm.open(Screen.Games(t.id))
    fun tileSettings(t: Tile): (() -> Unit)? = if (t.id.startsWith("__")) null else ({ vm.open(Screen.SystemEdit(t.id)) })

    PadEffect(vm) {
        when (it) {
            Pad.R1 -> vm.open(Screen.Apps)
            Pad.Y -> vm.open(Screen.Search)
            Pad.START -> vm.open(Screen.Settings)
            Pad.SELECT -> vm.set { s -> s.copy(platformGrid = !s.platformGrid) }
            else -> {}
        }
    }

    val last = d.settings.lastGameId?.let { id -> vm.allVisible().find { it.id == id } }
    Frame(
        "Cairn",
        listOf("A" to "Open", "Y" to "Search", "R1" to "Apps", "Select" to "View", "Start" to "Settings"),
        trailing = {
            if (last != null) CButton("Continue: " + last.title.take(22), { vm.play(last) }, primary = true)
        },
        headerCenter = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Mark(30.dp)
                Label("Cairn", size = 26, weight = FontWeight.SemiBold)
            }
        },
        status = true,
        hasTrailing = last != null,
        bar = {
            MainBar(
                vm, listOf("A" to "Open", "Y" to "Search", "R1" to "Apps", "Start" to "Settings"), emptySet(),
                if (grid) Icons.apps else Icons.list, { vm.set { s -> s.copy(platformGrid = !s.platformGrid) } },
            )
        },
    ) {
        if (tiles.isEmpty()) {
            EmptyState("No platforms yet", "Add a platform and point it at the folder with your games.") {
                CButton("Add a platform", { vm.dialog = Dlg.AddSystem }, Modifier.focusRequester(fr), primary = true)
            }
        } else if (grid) {
            LazyVerticalGrid(
                GridCells.Adaptive(190.dp), Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = sidePad(), vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                itemsIndexed(tiles) { i, t ->
                    FocusBox({ openTile(t) }, (if (i == 0) Modifier.focusRequester(fr) else Modifier).fillMaxWidth(), RoundedCornerShape(16.dp), background = p.surface, onLongClick = tileSettings(t)) {
                        Column(Modifier.padding(16.dp)) {
                            Label(t.name, size = 20, weight = FontWeight.SemiBold)
                            Spacer(Modifier.height(4.dp))
                            SubLabel(t.sub, maxLines = 2)
                            if (t.ok != null) {
                                Spacer(Modifier.height(8.dp))
                                Pill(if (t.ok) "Ready" else "Emulator missing", t.ok)
                            }
                        }
                    }
                }
                item { CButton("Add platform", { vm.dialog = Dlg.AddSystem }) }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = sidePad(), vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(tiles) { i, t ->
                    FocusBox({ openTile(t) }, (if (i == 0) Modifier.focusRequester(fr) else Modifier).fillMaxWidth(), background = p.surface, onLongClick = tileSettings(t)) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Label(t.name, size = 19, weight = FontWeight.Medium)
                                SubLabel(t.sub, maxLines = 1)
                            }
                            if (t.ok == false) { Spacer(Modifier.width(10.dp)); Pill("Emulator missing", false) }
                        }
                    }
                }
                item { CButton("Add platform", { vm.dialog = Dlg.AddSystem }) }
            }
        }
    }
}

// ======================= Games =======================

@Composable
fun GamesScreen(vm: AppViewModel, s: Screen.Games) {
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    val compact = LocalCompact.current
    val sys = vm.systemCfg(s.systemId)
    val special = s.systemId.startsWith("__")
    val title = when (s.systemId) {
        "__fav" -> "Favorites"
        "__recent" -> "Recent"
        else -> (sys?.name ?: "Games") + if (s.hidden) " · hidden" else ""
    }
    val games: List<GameEntry> = remember(d, s) {
        when (s.systemId) {
            "__fav" -> vm.favorites()
            "__recent" -> vm.recent()
            else -> vm.gamesOf(s.systemId, s.hidden)
        }
    }
    val cards = d.settings.gameCards && games.isNotEmpty()
    val grid = d.settings.gameGrid && !cards && games.isNotEmpty()
    val ratio = sys?.artRatio ?: "3:4"
    val reqs = remember { HashMap<Int, FocusRequester>() }
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    val rowState = rememberLazyListState()
    var fi by remember { mutableStateOf(0) }
    val fr = rememberAutoFocus()

    suspend fun focusIdx(i: Int) {
        if (i !in games.indices) return
        if (cards) rowState.scrollToItem((i - 1).coerceAtLeast(0)) else if (grid) gridState.scrollToItem(i) else listState.scrollToItem(i)
        delay(90)
        runCatching { reqs[i]?.requestFocus() }
    }

    // Start on the game that was played last (when the player wants that), otherwise on the first one.
    LaunchedEffect(Unit) {
        if (games.isNotEmpty()) {
            val last = if (d.settings.returnToGame) games.indexOfFirst { it.id == d.settings.lastGameId } else -1
            focusIdx(if (last > 0) last else 0)
        }
    }

    val scope = androidx.compose.runtime.rememberCoroutineScope()
    PadEffect(vm) { pad ->
        val g = games.getOrNull(fi)
        when (pad) {
            Pad.X -> {
                if (g != null) vm.dialog = Dlg.GameMenu(g)
            }
            Pad.Y -> {
                if (g != null) vm.toggleFavorite(g)
            }
            Pad.SELECT -> vm.cycleGameView()
            Pad.START -> vm.open(Screen.Settings)
            Pad.L1, Pad.R1 -> {
                if (!special && !s.hidden) {
                    val ids = d.systems.map { it.id }
                    val at = ids.indexOf(s.systemId)
                    if (at >= 0 && ids.size > 1) {
                        vm.switchPlatform(ids[(at + (if (pad == Pad.R1) 1 else ids.size - 1)) % ids.size])
                    }
                }
            }
            Pad.L2, Pad.R2 -> {
                if (games.isNotEmpty() && d.settings.sort == 0) {
                    val letters = games.map { it.title.take(1).uppercase() }
                    val cur = letters.getOrElse(fi) { "" }
                    val idx = if (pad == Pad.R2) {
                        letters.indexOfFirst { it > cur }
                    } else {
                        val prev = letters.filter { it < cur }.lastOrNull()
                        if (prev == null) 0 else letters.indexOfFirst { it == prev }
                    }
                    if (idx >= 0) scope.launch { focusIdx(idx) }
                }
            }
        }
    }

    val isPc = sys?.id == "pc" && !s.hidden
    val extras = buildList {
        if (isPc) add(BarAction("Add game", Icons.plus) { vm.dialog = Dlg.AddPcGame })
        if (!special && !s.hidden) add(BarAction("Platform", Icons.platform) { vm.open(Screen.SystemEdit(s.systemId)) })
    }
    val hints = if (isPc) listOf("A" to "Play", "X" to "Options") else listOf("A" to "Play", "X" to "Options", "Y" to "Favorite", "L2/R2" to "A–Z")

    Frame(
        title,
        hints,
        trailing = {},
        // these act on the highlighted game, so only a controller can use them. Touch uses a long press instead.
        inert = setOf("X", "Y", "L2", "R2"),
        headerCenter = {
            if (!special && !s.hidden && sys != null) PlatformTabs(vm, d.systems, s.systemId)
            else Label(title, size = 26, weight = FontWeight.SemiBold)
        },
        status = !compact,
        hasTrailing = false,
        bar = {
            MainBar(vm, hints, setOf("X", "Y", "L2", "R2"), if (cards) Icons.cards else if (grid) Icons.apps else Icons.list, { vm.cycleGameView() }, extras)
        },
    ) {
        if (games.isEmpty()) {
            EmptyState(
                if (s.hidden) "Nothing hidden" else "No games found",
                if (special) "Play something or mark a game as a favorite and it shows up here."
                else "Check that the folder is right and that the file types match, then scan again.",
            ) {
                if (!special && !s.hidden) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CButton("Platform settings", { vm.open(Screen.SystemEdit(s.systemId)) }, Modifier.focusRequester(fr), primary = true)
                        CButton("Scan again", { vm.rescan() })
                    }
                    Spacer(Modifier.height(4.dp))
                    CButton("Scan report", { vm.showScanReport(s.systemId) })
                }
            }
        } else if (cards) {
            GameCards(vm, games, ratio, fi, { fi = it }, reqs, rowState) { i -> scope.launch { focusIdx(i) } }
        } else if (grid) {
            LazyVerticalGrid(
                GridCells.Adaptive(if (ratio == "16:9") 220.dp else 140.dp), Modifier.fillMaxSize(), state = gridState,
                contentPadding = PaddingValues(horizontal = sidePad(), vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                itemsIndexed(games, key = { _, g -> g.id }) { i, g ->
                    val m = d.meta[g.id]
                    val req = reqs.getOrPut(i) { FocusRequester() }
                    FocusBox(
                        { vm.play(g) }, Modifier.fillMaxWidth().focusRequester(req),
                        RoundedCornerShape(14.dp), onFocus = { fi = i }, onLongClick = { vm.dialog = Dlg.GameMenu(g) },
                    ) {
                        // the title only shows on the selected cover, so the grid stays calm
                        Box(Modifier.padding(4.dp).clip(RoundedCornerShape(10.dp))) {
                            CoverArt(remember(m?.cover) { vm.coverOf(g) }, g.title, ratio, Modifier.fillMaxWidth())
                            if (m?.favorite == true) Label("★", Modifier.align(Alignment.TopEnd).padding(8.dp), 16, Color(0xFFF2D14B))
                            if (fi == i) {
                                Box(
                                    Modifier.align(Alignment.BottomStart).fillMaxWidth()
                                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))))
                                        .padding(start = 10.dp, end = 10.dp, top = 26.dp, bottom = 8.dp),
                                ) { Label(g.title, size = 14, color = Color.White, weight = FontWeight.SemiBold, maxLines = 2) }
                            }
                        }
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxSize()) {
                LazyColumn(Modifier.weight(1f), state = listState, contentPadding = PaddingValues(start = sidePad(), end = if (compact) sidePad() else 16.dp, top = 8.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    itemsIndexed(games, key = { _, g -> g.id }) { i, g ->
                        val m = d.meta[g.id]
                        val req = reqs.getOrPut(i) { FocusRequester() }
                        FocusBox(
                            { vm.play(g) }, Modifier.fillMaxWidth().focusRequester(req),
                            onFocus = { fi = i }, onLongClick = { vm.dialog = Dlg.GameMenu(g) },
                        ) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (compact) {
                                    CoverArt(remember(m?.cover) { vm.coverOf(g) }, g.title, ratio, Modifier.height(40.dp))
                                    Spacer(Modifier.width(12.dp))
                                }
                                Column(Modifier.weight(1f)) {
                                    Label((if (m?.favorite == true) "★ " else "") + g.title, size = 18)
                                    val details = listOfNotNull(
                                        m?.released?.let { Icons.calendar to it }, m?.genre?.let { Icons.tag to it },
                                        m?.developer?.let { Icons.developer to it }, m?.publisher?.let { Icons.publisher to it },
                                    )
                                    if (fi == i && !compact && details.isNotEmpty()) {
                                        Spacer(Modifier.height(4.dp))
                                        MetaLine(details)
                                    }
                                }
                                if (g.discs > 1) Pill(g.discs.toString() + " discs")
                                if (special) SubLabel(d.systems.find { it.id == g.systemId }?.name ?: "", maxLines = 1)
                            }
                        }
                    }
                }
                if (!compact) {
                    // the cover of the selected game sits to the right of the list
                    val shown = games.getOrNull(fi)
                    if (shown != null) {
                        Box(Modifier.fillMaxHeight().padding(top = 8.dp, bottom = 8.dp, end = sidePad()), contentAlignment = Alignment.TopCenter) {
                            CoverArt(remember(shown.id, d.meta[shown.id]?.cover) { vm.coverOf(shown) }, shown.title, ratio, Modifier.fillMaxHeight())
                        }
                    }
                }
            }
        }
    }
}

/** One game at a time: a card with the cover, the details and the summary, and a strip of the games around it. */
@Composable
private fun GameCards(
    vm: AppViewModel, games: List<GameEntry>, ratio: String, fi: Int, onFi: (Int) -> Unit,
    reqs: HashMap<Int, FocusRequester>, rowState: androidx.compose.foundation.lazy.LazyListState, onSelect: (Int) -> Unit,
) {
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    val compact = LocalCompact.current
    val g = games.getOrNull(fi.coerceIn(0, games.lastIndex)) ?: return
    val m = d.meta[g.id]
    val side = sidePad()
    val shape = RoundedCornerShape(20.dp)
    val info = listOfNotNull(
        if (g.discs > 1) g.discs.toString() + " discs" else null,
        vm.emulatorFor(g)?.name,
        m?.lastPlayed?.takeIf { it > 0 }?.let { "played " + agoText(it) },
    ).joinToString("  ·  ")
    val meta = listOfNotNull(
        m?.released?.let { "Release date" to it }, m?.genre?.let { "Genre" to it },
        m?.developer?.let { "Developer" to it }, m?.publisher?.let { "Publisher" to it },
    )
    val summary = m?.summary
    val ratioF = ratioValue(ratio)

    // a swipe sideways moves to the next or the previous game
    val swipe = Modifier.pointerInput(fi, games.size) {
        var dx = 0f
        detectHorizontalDragGestures(
            onDragStart = { dx = 0f },
            onDragEnd = {
                if (dx < -80f && fi < games.lastIndex) onSelect(fi + 1)
                else if (dx > 80f && fi > 0) onSelect(fi - 1)
            },
            onHorizontalDrag = { _, amount -> dx += amount },
        )
    }

    @Composable
    fun Strip(height: Dp) {
        LazyRow(
            Modifier.fillMaxWidth(), state = rowState,
            contentPadding = PaddingValues(horizontal = side, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(games, key = { _, x -> x.id }) { i, x ->
                val req = reqs.getOrPut(i) { FocusRequester() }
                FocusBox(
                    { if (i == fi) vm.play(x) else onSelect(i) },
                    Modifier.focusRequester(req).height(height),
                    RoundedCornerShape(10.dp), onFocus = { onFi(i) }, onLongClick = { vm.dialog = Dlg.GameMenu(x) },
                ) {
                    Box(Modifier.alpha(if (i == fi) 1f else 0.72f)) {
                        CoverArt(remember(x.id, d.meta[x.id]?.cover) { vm.coverOf(x) }, x.title, ratio, Modifier.height(height))
                    }
                }
            }
        }
    }

    if (compact) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Column(
                Modifier.padding(horizontal = side, vertical = 8.dp).fillMaxWidth().then(swipe)
                    .lift(10.dp, shape, p.accent).clip(shape).background(p.surface2).border(2.dp, p.accent, shape).padding(18.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    CoverArt(remember(g.id, m?.cover) { vm.coverOf(g) }, g.title, ratio, Modifier.height(170.dp))
                    Column(Modifier.weight(1f)) {
                        Label(g.title, size = 22, weight = FontWeight.SemiBold, maxLines = 3)
                        if (info.isNotEmpty()) SubLabel(info, Modifier.padding(top = 4.dp), 13, 2)
                        meta.take(3).forEach { (k, v) ->
                            Spacer(Modifier.height(8.dp))
                            Label(k, size = 12, color = p.sub)
                            Label(v, size = 15, maxLines = 2)
                        }
                    }
                }
                if (!summary.isNullOrBlank()) Label(summary, Modifier.padding(top = 16.dp), 15, p.text.copy(alpha = 0.85f), maxLines = 6)
                Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CButton("Play", { vm.play(g) }, Modifier.weight(1f), primary = true)
                    CButton("Options", { vm.dialog = Dlg.GameMenu(g) })
                }
            }
            Row(Modifier.fillMaxWidth().padding(start = side, end = side, top = 14.dp, bottom = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Label("NEXT UP", size = 12, color = p.sub, weight = FontWeight.SemiBold)
                Label((fi + 1).toString() + " / " + games.size, size = 12, color = p.sub)
            }
            Strip(84.dp)
        }
    } else {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val stripH = 76.dp
            val cardH = (maxHeight - stripH - 28.dp).coerceIn(170.dp, 276.dp)
            val small = cardH < 250.dp
            val pad = if (small) 14.dp else 20.dp
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                Row(
                    Modifier.padding(horizontal = side).fillMaxWidth().height(cardH).then(swipe)
                        .lift(10.dp, shape, p.accent).clip(shape).background(p.surface2).border(2.dp, p.accent, shape).padding(pad),
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                ) {
                    CoverArt(remember(g.id, m?.cover) { vm.coverOf(g) }, g.title, ratio, Modifier.height(cardH - pad * 2))
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        Label(g.title, size = if (small) 24 else 28, weight = FontWeight.SemiBold)
                        if (!small && info.isNotEmpty()) SubLabel(info, Modifier.padding(top = 2.dp), 14, 1)
                        if (meta.isNotEmpty()) {
                            Spacer(Modifier.height(if (small) 4.dp else 12.dp))
                            if (small) SubLabel((listOf(info).filter { it.isNotEmpty() } + meta.map { it.second }).joinToString("  ·  "), size = 14, maxLines = 1)
                            else MetaColumns(meta)
                        } else if (small && info.isNotEmpty()) SubLabel(info, Modifier.padding(top = 2.dp), 14, 1)
                        if (!summary.isNullOrBlank()) Label(summary, Modifier.padding(top = if (small) 6.dp else 12.dp), 15, p.text.copy(alpha = 0.85f), maxLines = if (small) 2 else 3)
                        Spacer(Modifier.weight(1f))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CButton("Play", { vm.play(g) }, primary = true)
                            CButton("Options", { vm.dialog = Dlg.GameMenu(g) })
                            Spacer(Modifier.weight(1f))
                            SubLabel((fi + 1).toString() + " / " + games.size, size = 14, maxLines = 1)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Strip(stripH)
            }
        }
    }
}

// ======================= Apps =======================

@Composable
fun AppsScreen(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    val fr = rememberAutoFocus()
    val grid = d.settings.appsGrid

    PadEffect(vm) {
        when (it) {
            Pad.L1 -> vm.back()
            Pad.SELECT -> vm.set { x -> x.copy(appsGrid = !x.appsGrid) }
            Pad.START -> vm.open(Screen.Settings)
            else -> {}
        }
    }

    Frame(
        "Apps", listOf("A" to "Open", "B" to "Back", "L1" to "Platforms", "Select" to "View"),
        trailing = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CButton(if (grid) "List" else "Grid", { vm.set { x -> x.copy(appsGrid = !x.appsGrid) } })
                CButton("Home app", { vm.openHomeSettings() })
            }
        },
    ) {
        if (grid) {
            LazyVerticalGrid(
                GridCells.Adaptive(110.dp), Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = sidePad(), vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(vm.apps, key = { _, a -> a.pkg }) { i, a ->
                    FocusBox({ vm.openApp(a.pkg) }, (if (i == 0) Modifier.focusRequester(fr) else Modifier).fillMaxWidth(), RoundedCornerShape(14.dp)) {
                        Column(Modifier.padding(10.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            AppIcon(a.pkg, 52.dp)
                            Spacer(Modifier.height(6.dp))
                            Label(a.label, size = 13, maxLines = 2)
                        }
                    }
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = sidePad(), vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                itemsIndexed(vm.apps, key = { _, a -> a.pkg }) { i, a ->
                    FocusBox({ vm.openApp(a.pkg) }, (if (i == 0) Modifier.focusRequester(fr) else Modifier).fillMaxWidth()) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            AppIcon(a.pkg, 32.dp)
                            Spacer(Modifier.width(12.dp))
                            Label(a.label, Modifier.weight(1f), 18)
                            SubLabel(a.pkg, maxLines = 1, size = 12)
                        }
                    }
                }
            }
        }
    }
}

// ======================= Search =======================

@Composable
fun SearchScreen(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    val results = remember(vm.query, d) { vm.search(vm.query) }
    val fr = rememberAutoFocus()
    val keys = ("ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789").map { it.toString() }

    val compact = LocalCompact.current
    val field = remember { FocusRequester() }
    val results2 = @Composable { mod: Modifier ->
        if (vm.query.isBlank()) {
            EmptyState("Search every platform", if (compact) "Type a title above." else "Pick letters on the left. Results show up here.")
        } else if (results.isEmpty()) {
            EmptyState("Nothing found", "No game title contains \"" + vm.query + "\".")
        } else {
            LazyColumn(mod, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                itemsIndexed(results, key = { _, g -> g.id }) { _, g ->
                    FocusBox({ vm.play(g) }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Label(g.title, Modifier.weight(1f), 18)
                            SubLabel(d.systems.find { it.id == g.systemId }?.name ?: "", maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    Frame("Search", listOf("A" to "Select", "B" to "Back")) {
        if (compact) {
            // on a phone the system keyboard is the better tool
            LaunchedEffect(Unit) { delay(150); runCatching { field.requestFocus() } }
            Column(Modifier.fillMaxSize().padding(horizontal = sidePad())) {
                Box(Modifier.fillMaxWidth().lift(2.dp, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)).background(p.surface).padding(horizontal = 14.dp, vertical = 14.dp)) {
                    if (vm.query.isEmpty()) Label("Type a title", size = 18, color = p.sub)
                    androidx.compose.foundation.text.BasicTextField(
                        value = vm.query, onValueChange = { vm.query = it },
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(color = p.text, fontSize = 18.sp),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(p.accent),
                        modifier = Modifier.fillMaxWidth().focusRequester(field),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Box(Modifier.weight(1f).fillMaxWidth()) { results2(Modifier.fillMaxSize()) }
            }
        } else {
            Row(Modifier.fillMaxSize().padding(horizontal = sidePad()), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column(Modifier.width(380.dp)) {
                    Box(Modifier.fillMaxWidth().lift(2.dp, RoundedCornerShape(10.dp)).clip(RoundedCornerShape(10.dp)).background(p.surface).padding(horizontal = 14.dp, vertical = 12.dp)) {
                        Label(if (vm.query.isEmpty()) "Type a title" else vm.query, size = 20, color = if (vm.query.isEmpty()) p.sub else p.text)
                    }
                    Spacer(Modifier.height(10.dp))
                    keys.chunked(7).forEachIndexed { r, row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(bottom = 4.dp)) {
                            row.forEachIndexed { c, k ->
                                FocusBox({ vm.query += k.lowercase() }, (if (r == 0 && c == 0) Modifier.focusRequester(fr) else Modifier).size(52.dp), RoundedCornerShape(10.dp), background = p.surface) {
                                    Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) { Label(k, size = 18) }
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CButton("Space", { vm.query += " " })
                        CButton("Delete", { vm.query = vm.query.dropLast(1) })
                        CButton("Clear", { vm.query = "" })
                    }
                }
                Box(Modifier.weight(1f).fillMaxHeight()) { results2(Modifier.fillMaxSize()) }
            }
        }
    }
}

// ======================= Platform settings =======================

@Composable
fun SystemEditScreen(vm: AppViewModel, id: String) {
    val d by vm.data.collectAsState()
    val sys = vm.systemCfg(id)
    val fr = rememberAutoFocus()
    if (sys == null) { EmptyState("Platform removed", "Go back."); return }
    val emu = Catalog.all(d).find { it.id == sys.emulatorId }
    val games = d.games[id].orEmpty()
    val folderOk = sys.folder.isNotBlank() && File(sys.folder).let { it.isDirectory && it.canRead() }
    val ratios = listOf("1:1", "3:4", "2:3", "16:9")
    val hiddenN = vm.gamesOf(id, true).size

    Frame(
        sys.name, listOf("A" to "Select", "B" to "Back"),
        trailing = {
            CButton("Sync · " + games.size, { vm.syncSystem(id) }, primary = true)
        },
    ) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = sidePad(), vertical = 4.dp)) {
            item { SectionTitle("Setup") }
            item {
                SettingRow(
                    if (id == "pc") "GameNative export folder" else "ROM folder",
                    sys.folder.ifBlank { "Not set" } + if (id == "pc") "\nUse GameNative's frontend export, then pick the folder it writes to. If each store has its own folder, pick their common parent." else "",
                    modifier = Modifier.focusRequester(fr),
                ) {
                    vm.pickFolder?.invoke { path ->
                        vm.updateSystem(id) { it.copy(folder = path) }
                        vm.syncSystem(id)
                    }
                }
            }
            item { SettingRow("Emulator", emu?.let { if (vm.isInstalled(it)) "Installed" else "Not installed" }, emu?.name ?: "None") { vm.dialog = Dlg.Emulator(id, null) } }
            item { SettingRow("Launch command", if (sys.customLaunch != null) "Custom command in use" else "Built in for this emulator", "Edit") { vm.open(Screen.LaunchEdit(id)) } }

            item { SectionTitle("Library") }
            item { ToggleRow("Combine multi disc games", "One entry for games with an .m3u playlist", sys.multiDisc) { v -> vm.updateSystem(id) { it.copy(multiDisc = v) } } }
            item { SettingRow("Hidden games", if (hiddenN == 0) "None" else "$hiddenN hidden", "Show") { vm.open(Screen.Games(id, true)) } }

            item { SectionTitle("Artwork") }
            item { ChoiceRow("Box art shape", "Used for covers on this platform", ratios, ratios.indexOf(sys.artRatio).coerceAtLeast(0)) { i -> vm.updateSystem(id) { it.copy(artRatio = ratios[i]) } } }
            item { SettingRow("Find missing covers", "Uses " + vm.currentScraper().name) { vm.autoCovers(id) } }
            item { SettingRow("Fetch game details", "Release date, genre, developer, publisher and summary from TheGamesDB") { vm.fetchDetails(id) } }
            item { SettingRow("Scan report", "Shows what the scan sees in this folder, for when games are missing") { vm.showScanReport(id) } }

            item { SectionTitle("Status") }
            item {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CheckLine("Emulator installed", emu != null && vm.isInstalled(emu), emu?.name ?: "Choose an emulator")
                    CheckLine("Folder can be read", folderOk, if (folderOk) sys.folder else "Check the folder and the All files access permission")
                    CheckLine("Games found", games.isNotEmpty(), games.size.toString() + " games")
                    if (emu != null) {
                        val how = when (emu.kind) {
                            LaunchKind.DIRECT -> if (emu.verified) "Starts the game directly" else "Starts the game directly. Not verified on a device yet"
                            LaunchKind.SHORTCUT -> "Uses home screen shortcuts. Cairn must be the home app"
                            LaunchKind.LEARNED -> "Uses shortcuts, or one you teach it per game"
                            LaunchKind.OPEN_ONLY -> "Only opens the app"
                        }
                        CheckLine("Launch method", emu.verified, how)
                        if (emu.note.isNotBlank()) SubLabel(emu.note, maxLines = 4)
                    }
                    if (emu?.id == "retroarch") SubLabel("Cairn cannot see RetroArch's cores. If a game does not start, install the core inside RetroArch.", maxLines = 3)
                }
            }

            item { SectionTitle("Danger zone") }
            item {
                SettingRow("Remove platform", "Games stay on your device. Only Cairn forgets them") {
                    vm.dialog = Dlg.Confirm("Remove " + sys.name + "?", "Cairn forgets this platform, its covers and favorites. Your files are not touched.") { vm.removeSystem(id) }
                }
            }
        }
    }
}

@Composable
fun CheckLine(title: String, ok: Boolean, detail: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Pill(if (ok) "OK" else "!", ok)
        Spacer(Modifier.width(10.dp))
        Column {
            Label(title, size = 16)
            SubLabel(detail, maxLines = 2)
        }
    }
}

// ======================= Launch command editor =======================

@Composable
fun LaunchEditScreen(vm: AppViewModel, id: String) {
    val d by vm.data.collectAsState()
    val sys = vm.systemCfg(id) ?: return
    val emu = Catalog.all(d).find { it.id == sys.emulatorId }
    val base: LaunchSpec = sys.customLaunch ?: emu?.spec ?: LaunchSpec()
    var mode by remember { mutableStateOf(0) }
    val fr = rememberAutoFocus()

    fun save(spec: LaunchSpec) = vm.updateSystem(id) { it.copy(customLaunch = spec) }

    Frame("Launch command · " + sys.name, listOf("A" to "Edit", "B" to "Back")) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = sidePad(), vertical = 4.dp)) {
            item {
                Segmented(listOf("Form", "Command line"), mode, { mode = it }, Modifier.padding(vertical = 6.dp), focus = fr)
            }
            item {
                SubLabel(
                    "Cairn turns this into an Android intent and starts it. It is never run as a shell command, so only the options listed here are understood.",
                    Modifier.padding(horizontal = 14.dp, vertical = 4.dp), 14, 3,
                )
            }
            if (mode == 1) {
                item { SectionTitle("Command") }
                item {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp).lift(2.dp, RoundedCornerShape(10.dp)).background(LocalPal.current.surface, RoundedCornerShape(10.dp)).padding(12.dp)) {
                        Label(LaunchEngine.specToCommand(base), size = 14, maxLines = 8)
                    }
                }
                item {
                    SettingRow("Edit command", "For example: am start -n pkg/.Activity -e ROM {file.path}", "Edit") {
                        vm.dialog = Dlg.Text("Launch command", LaunchEngine.specToCommand(base)) { text ->
                            val spec = LaunchEngine.parseCommand(text)
                            if (spec == null) vm.say("No package found. Use -n package/activity or -p package.") else save(spec)
                        }
                    }
                }
            } else {
                item { SectionTitle("Target") }
                item { SettingRow("Package", "Use {pkg} for the emulator chosen above", base.packageName) { vm.dialog = Dlg.Text("Package", base.packageName) { v -> save(base.copy(packageName = v.trim().ifBlank { "{pkg}" })) } } }
                item { SettingRow("Activity", "Starts with a dot to add the package name", base.activity ?: "Not set") { vm.dialog = Dlg.Text("Activity", base.activity ?: "") { v -> save(base.copy(activity = v.trim().ifBlank { null })) } } }
                item { SettingRow("Action", null, base.action ?: "Not set") { vm.dialog = Dlg.Text("Action", base.action ?: "") { v -> save(base.copy(action = v.trim().ifBlank { null })) } } }
                item { SettingRow("Data", "For example {file.uri}", base.data ?: "Not set") { vm.dialog = Dlg.Text("Data", base.data ?: "") { v -> save(base.copy(data = v.trim().ifBlank { null })) } } }
                item { SettingRow("MIME type", null, base.mime ?: "Not set") { vm.dialog = Dlg.Text("MIME type", base.mime ?: "") { v -> save(base.copy(mime = v.trim().ifBlank { null })) } } }
                item { SectionTitle("Extras") }
                itemsIndexed(base.extras) { i, e ->
                    SettingRow(e.key, "Type: " + e.type, e.value.take(26)) {
                        vm.dialog = Dlg.Confirm("Remove extra \"" + e.key + "\"?", "It will no longer be sent to the emulator.") { save(base.copy(extras = base.extras.filterIndexed { n, _ -> n != i })) }
                    }
                }
                item {
                    SettingRow("Add extra", "Key and value, as text") {
                        vm.dialog = Dlg.Text("Extra as key=value", "") { v ->
                            val k = v.substringBefore('=').trim()
                            if (k.isNotBlank() && v.contains('=')) save(base.copy(extras = base.extras + app.cairn.frontend.Extra(k, v.substringAfter('=').trim())))
                            else vm.say("Write it as key=value")
                        }
                    }
                }
            }
            item { SectionTitle("Placeholders") }
            item {
                SubLabel(
                    "{file.path} {file.uri} {file.name} {file.stem} {rom.dir} {core} {disc.m3u} {pkg} {game.id} {game.source} {game.extra} {game.title}",
                    Modifier.padding(horizontal = 14.dp), 13, 4,
                )
            }
            item { SectionTitle("Reset") }
            item {
                SettingRow("Use the built in command again", if (sys.customLaunch == null) "Already in use" else "Removes your custom command") {
                    vm.updateSystem(id) { it.copy(customLaunch = null) }
                    vm.say("Back to the built in command")
                }
            }
        }
    }
}

// ======================= First run =======================

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun FirstRunScreen(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    var step by remember { mutableStateOf(0) }
    var access by remember { mutableStateOf(vm.hasStorageAccess()) }
    val fr = rememberAutoFocus(step)
    LaunchedEffect(step) {
        while (step == 1) { access = vm.hasStorageAccess(); delay(800) }
    }
    Frame("Welcome", listOf("A" to "Select")) {
        Column(Modifier.fillMaxSize().padding(horizontal = if (LocalCompact.current) 24.dp else 56.dp), verticalArrangement = Arrangement.Center) {
            Label("Step " + (step + 1) + " of 4", size = 14, color = LocalPal.current.sub)
            Spacer(Modifier.height(8.dp))
            when (step) {
                0 -> {
                    Mark(64.dp)
                    Label("Cairn", size = 34, weight = FontWeight.SemiBold)
                    SubLabel("A quiet launcher for your retro games. It starts your emulators and keeps your library tidy. Games and artwork stay on your device.", Modifier.padding(vertical = 8.dp), 17, 4)
                    CButton("Start", { step = 1 }, Modifier.focusRequester(fr), primary = true)
                }
                1 -> {
                    Label("Allow access to your files", size = 26, weight = FontWeight.SemiBold)
                    SubLabel("Cairn needs the \"All files\" permission to read your ROM folders. Nothing is uploaded.", Modifier.padding(vertical = 8.dp), 17, 3)
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!access) CButton("Open the permission screen", { vm.requestStorageAccess() }, Modifier.focusRequester(fr), primary = true)
                        else { Pill("Allowed", true); CButton("Next", { step = 2 }, Modifier.focusRequester(fr), primary = true) }
                        if (!access) CButton("Skip for now", { step = 2 })
                    }
                }
                2 -> {
                    Label("Where are your games?", size = 26, weight = FontWeight.SemiBold)
                    SubLabel("Pick the folder that holds one folder per platform, for example Roms/snes. Cairn adds the platforms it finds. You can change everything later.", Modifier.padding(vertical = 8.dp), 17, 4)
                    if (d.settings.romRoot.isNotBlank()) {
                        SubLabel(d.settings.romRoot + "  ·  " + d.systems.size + " platforms", Modifier.padding(bottom = 8.dp), 15, 2)
                    }
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CButton(if (d.settings.romRoot.isBlank()) "Choose folder" else "Choose another", {
                            vm.pickFolder?.invoke { path ->
                                vm.set { it.copy(romRoot = path) }
                                Catalog.systems.forEach { def -> if (Scanner.findFolder(path, def) != null) vm.addSystem(def) }
                            }
                        }, Modifier.focusRequester(fr), primary = d.settings.romRoot.isBlank())
                        CButton("Next", { step = 3 }, primary = d.settings.romRoot.isNotBlank())
                    }
                }
                else -> {
                    Label("Make it yours", size = 26, weight = FontWeight.SemiBold)
                    SubLabel("Pick a look. The rest is in Settings.", Modifier.padding(vertical = 8.dp), 17, 2)
                    Segmented(listOf("Light", "Dark", "AMOLED", "System"), d.settings.theme.ordinal, { i -> vm.set { it.copy(theme = app.cairn.frontend.ThemeMode.values()[i]) } }, focus = fr)
                    Spacer(Modifier.height(14.dp))
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CButton("Finish", { vm.finishFirstRun() }, primary = true)
                        CButton("Use Cairn as home app", { vm.openHomeSettings() })
                    }
                }
            }
        }
    }
}
