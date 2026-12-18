package app.cairn.frontend.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.cairn.frontend.AppViewModel
import app.cairn.frontend.Dlg
import app.cairn.frontend.GameEntry
import app.cairn.frontend.Pad
import app.cairn.frontend.Screen
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import java.io.File

private fun fileOf(path: String?): File? = path?.let { File(it) }?.takeIf { it.exists() }

private val Star = Color(0xFFF2D14B)

/** The picture behind a screen: a hero (or the cover when there is no hero), blurred or sharp, with a scrim so text stays readable. */
@Composable
private fun Backdrop(hero: File?, cover: File?, blurred: Boolean) {
    val p = LocalPal.current
    Box(Modifier.fillMaxSize().background(p.bg)) {
        val src = hero ?: cover
        if (src != null) {
            val soft = blurred || hero == null
            AsyncImage(
                model = src, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().then(if (soft) Modifier.blur(if (blurred) 22.dp else 30.dp, BlurredEdgeTreatment.Unbounded) else Modifier),
            )
        }
        // stronger toward the bottom, where the text sits
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(p.bg.copy(alpha = 0.35f), p.bg.copy(alpha = 0.55f), p.bg.copy(alpha = 0.94f)))))
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(p.bg.copy(alpha = 0.7f), Color.Transparent))))
    }
}

@Composable
private fun RoundButton(onClick: () -> Unit, size: Dp = 48.dp, content: @Composable () -> Unit) {
    val p = LocalPal.current
    FocusBox(onClick, Modifier.size(size), CircleShape, background = p.surface) {
        Box(Modifier.align(Alignment.Center)) { content() }
    }
}

// ======================= game page =======================

/** The page of one game: hero art, logo, Play, details. A opens it from every list. */
@Composable
fun GamePageScreen(vm: AppViewModel, id: String) {
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    val compact = LocalCompact.current
    val g = vm.gameById(id)
    if (g == null) {
        LaunchedEffect(id) { vm.back() }
        return
    }
    LaunchedEffect(g.id) { vm.ensureArt(g) }
    val m = d.meta[g.id]
    val hero = remember(m?.hero) { fileOf(m?.hero) }
    val logo = remember(m?.logo) { fileOf(m?.logo) }
    val cover = remember(m?.cover) { vm.coverOf(g) }
    val sys = vm.systemCfg(g.systemId)
    val fr = rememberAutoFocus()

    PadEffect(vm) {
        when (it) {
            Pad.X -> vm.dialog = Dlg.GameMenu(g)
            Pad.Y -> vm.toggleFavorite(g)
            else -> {}
        }
    }

    val info = listOfNotNull(
        sys?.name,
        vm.emulatorFor(g)?.name ?: "No emulator",
        if (g.discs > 1) g.discs.toString() + " discs" else null,
    ).joinToString("  ·  ")
    val meta = listOfNotNull(
        m?.released?.let { "Release date" to it }, m?.genre?.let { "Genre" to it },
        m?.developer?.let { "Developer" to it }, m?.publisher?.let { "Publisher" to it },
    )
    val last = m?.lastPlayed?.takeIf { it > 0 }?.let { agoText(it) }

    Box(Modifier.fillMaxSize()) {
        Backdrop(hero, cover, blurred = false)
        Frame(
            "", listOf("A" to "Play", "Y" to "Favorite", "B" to "Back"),
            headerCenter = { }, status = !compact, hasTrailing = false,
        ) {
            val fav = m?.favorite == true
            @Composable
            fun Title() {
                if (logo != null) AsyncImage(logo, g.title, Modifier.heightIn(max = if (compact) 70.dp else 96.dp).widthIn(max = 420.dp), contentScale = ContentScale.Fit, alignment = Alignment.CenterStart)
                else Label(g.title, size = if (compact) 26 else 34, weight = FontWeight.SemiBold, maxLines = 2)
            }

            @Composable
            fun Actions() {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    FocusBox({ vm.play(g) }, Modifier.focusRequester(fr).heightIn(min = 52.dp), RoundedCornerShape(50), background = p.accent) {
                        Label("▶  Play", Modifier.padding(horizontal = 34.dp, vertical = 14.dp), 18, p.onAccent, FontWeight.SemiBold)
                    }
                    RoundButton({ vm.toggleFavorite(g) }) { Label(if (fav) "★" else "☆", size = 22, color = if (fav) Star else p.text) }
                    RoundButton({ vm.dialog = Dlg.GameMenu(g) }) { SvgIcon(Icons.settings, size = 22.dp) }
                }
            }

            @Composable
            fun Details(modifier: Modifier) {
                Column(modifier) {
                    if (last != null) Label("Last played  " + last, size = 14, color = p.sub)
                    if (meta.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        if (compact) meta.forEach { (k, v) -> Label(k, size = 12, color = p.sub); Label(v, size = 15, maxLines = 2) } else MetaColumns(meta)
                    }
                    if (!m?.summary.isNullOrBlank()) Label(m?.summary ?: "", Modifier.padding(top = 10.dp), 15, p.text.copy(alpha = 0.88f), maxLines = if (compact) 6 else 3)
                    SubLabel(info, Modifier.padding(top = 10.dp), 14, 1)
                }
            }

            if (compact) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (hero == null && cover != null) CoverArt(cover, g.title, sys?.artRatio ?: "2:3", Modifier.height(170.dp))
                    Title()
                    Actions()
                    Details(Modifier.fillMaxWidth())
                }
            } else {
                Row(Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.Bottom) {
                    if (hero == null) CoverArt(cover, g.title, sys?.artRatio ?: "2:3", Modifier.fillMaxHeight(0.7f).align(Alignment.Bottom))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Title()
                        Actions()
                        Details(Modifier.fillMaxWidth(0.8f))
                    }
                }
            }
        }
    }
}

// ======================= showcase =======================

/** The Showcase style of the games screen: blurred hero background, the focused game as a landscape card, the next covers in a row. */
@Composable
fun ShowcaseScreen(vm: AppViewModel, s: Screen.Games) {
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    val compact = LocalCompact.current
    val special = s.systemId.startsWith("__")
    val sys = vm.systemCfg(s.systemId)
    val title = when (s.systemId) {
        "__fav" -> "Favorites"
        "__recent" -> "Recent"
        else -> sys?.name ?: "Games"
    }
    val games: List<GameEntry> = remember(d, s) {
        when (s.systemId) {
            "__fav" -> vm.favorites()
            "__recent" -> vm.recent()
            else -> vm.gamesOf(s.systemId, false)
        }
    }
    var idx by remember(s.systemId) { mutableStateOf(0) }
    val fr = rememberAutoFocus(s.systemId)
    LaunchedEffect(s.systemId, games.size) {
        val last = if (d.settings.returnToGame) games.indexOfFirst { it.id == d.settings.lastGameId } else -1
        idx = if (last > 0) last else 0
    }
    val at = idx.coerceIn(0, (games.size - 1).coerceAtLeast(0))
    val g = games.getOrNull(at)

    // the background follows the focused game after a short pause, so scrolling quickly does not flicker
    var bgId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(g?.id) {
        if (g != null) { vm.ensureArt(g); delay(300); bgId = g.id }
    }
    val bgGame = games.find { it.id == bgId } ?: g

    fun menu() {
        val root = d.settings.rootGranted
        val items = buildList { add("Settings"); add("Apps"); if (root) add("Switch apps"); add("Use Classic style"); if (!special) add("Platform settings"); add("Add platform") }
        vm.dialog = Dlg.Pick("Menu", items, -1) { i ->
            when (items[i]) {
                "Settings" -> vm.open(Screen.Settings)
                "Apps" -> vm.open(Screen.Apps)
                "Switch apps" -> vm.openSwitcher()
                "Use Classic style" -> vm.set { x -> x.copy(gameStyle = 0) }
                "Platform settings" -> vm.open(Screen.SystemEdit(s.systemId))
                else -> vm.dialog = Dlg.AddSystem
            }
        }
    }

    PadEffect(vm) { pad ->
        when (pad) {
            Pad.X -> if (g != null) vm.dialog = Dlg.GameMenu(g)
            Pad.Y -> if (g != null) vm.toggleFavorite(g)
            Pad.START -> vm.open(Screen.Settings)
            Pad.L1, Pad.R1 -> {
                val ids = vm.cycleIds()
                val i = ids.indexOf(s.systemId)
                if (i >= 0 && ids.size > 1) vm.switchPlatform(ids[(i + (if (pad == Pad.R1) 1 else ids.size - 1)) % ids.size])
            }
            else -> {}
        }
    }

    val hints = listOf("A" to "Open", "Y" to "Favorite", "L1/R1" to "Platform", "B" to "Platforms")
    val noArt = !vm.canFetchArt() && d.meta.values.none { it.hero != null }

    Box(Modifier.fillMaxSize()) {
        Crossfade(bgGame?.id, label = "showcaseBg") { gid ->
            val gm = gid?.let { d.meta[it] }
            val gg = games.find { it.id == gid }
            Backdrop(fileOf(gm?.hero), gg?.let { vm.coverOf(it) }, blurred = true)
        }
        Frame(
            title, hints,
            trailing = {
                RoundButton({ vm.open(Screen.Search) }, 44.dp) { SvgIcon(Icons.search, size = 20.dp) }
                Spacer(Modifier.width(8.dp))
                RoundButton({ menu() }, 44.dp) { SvgIcon(Icons.more, size = 20.dp) }
            },
            headerCenter = { PlatformTabs(vm, d.systems, s.systemId) },
            status = !compact,
            hasTrailing = true,
            bar = {
                if (compact) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Start, verticalAlignment = Alignment.CenterVertically) { HintItems(listOf("A" to "Open", "L1/R1" to "Platform"), emptySet()) }
                        StatusBar()
                    }
                } else HintBar(hints)
            },
        ) {
            if (games.isEmpty()) {
                EmptyState("No games found", if (special) "Play something or mark a game as a favorite and it shows up here." else "Check the platform's folder, then scan again.") {
                    if (!special) CButton("Scan again", { vm.rescan() }, Modifier.focusRequester(fr), primary = true)
                }
            } else if (noArt) {
                EmptyState("Showcase looks best with artwork", "It shows a large background picture of each game. Those come from SteamGridDB, which needs a free key.") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CButton("Add SteamGridDB key", { vm.settingsPage = 3; vm.open(Screen.Settings) }, Modifier.focusRequester(fr), primary = true)
                        CButton("Use Classic", { vm.set { x -> x.copy(gameStyle = 0) } })
                    }
                }
            } else if (g != null) {
                val m = d.meta[g.id]
                val ratio = if (special) d.settings.favCoverShape else (sys?.artRatio ?: "2:3")
                val rowState = rememberLazyListState()
                val swipe = Modifier.pointerInput(at, games.size) {
                    var dx = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { dx = 0f },
                        onDragEnd = { if (dx < -80f && at < games.lastIndex) idx = at + 1 else if (dx > 80f && at > 0) idx = at - 1 },
                        onHorizontalDrag = { _, a -> dx += a },
                    )
                }
                BoxWithConstraints(Modifier.fillMaxSize().then(swipe)) {
                    val side = if (compact) 16.dp else 28.dp
                    // the landscape card takes about 45% of the height, the covers below it the rest
                    val cardH = if (compact) ((maxWidth - side * 2) * 9f / 16f).coerceAtMost(maxHeight * 0.4f) else (maxHeight * 0.46f).coerceIn(120.dp, 260.dp)
                    val rowH = if (compact) 110.dp else (maxHeight * 0.30f).coerceIn(90.dp, 190.dp)
                    Column(Modifier.fillMaxSize().padding(horizontal = side, vertical = 6.dp), verticalArrangement = Arrangement.Bottom) {
                        Label(g.title, size = if (compact) 22 else 28, weight = FontWeight.SemiBold, maxLines = 1)
                        SubLabel(
                            (at + 1).toString() + " / " + games.size + "  ·  " + (vm.emulatorFor(g)?.name ?: "No emulator") +
                                (if (special) "  ·  " + (d.systems.find { it.id == g.systemId }?.name ?: "") else ""),
                            Modifier.padding(bottom = 8.dp), 14, 1,
                        )
                        val wide = fileOf(m?.wide) ?: fileOf(m?.hero)
                        val cover = vm.coverOf(g)
                        FocusBox(
                            { vm.openGame(g) },
                            Modifier.height(cardH).aspectRatio(16f / 9f).focusRequester(fr)
                                .onPreviewKeyEvent { e ->
                                    val left = e.key == Key.DirectionLeft
                                    val right = e.key == Key.DirectionRight
                                    if (!left && !right) return@onPreviewKeyEvent false
                                    if (e.type == KeyEventType.KeyDown) {
                                        if (right && at < games.lastIndex) idx = at + 1
                                        if (left && at > 0) idx = at - 1
                                    }
                                    true
                                },
                            RoundedCornerShape(14.dp), onLongClick = { vm.dialog = Dlg.GameMenu(g) },
                        ) {
                            Crossfade(g.id, label = "showcaseCard") { _ ->
                                Box(Modifier.fillMaxSize().background(p.surface2)) {
                                    when {
                                        wide != null -> AsyncImage(wide, g.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                        cover != null -> {
                                            AsyncImage(cover, null, Modifier.fillMaxSize().blur(24.dp, BlurredEdgeTreatment.Unbounded), contentScale = ContentScale.Crop)
                                            AsyncImage(cover, g.title, Modifier.fillMaxHeight().aspectRatio(ratioValue(ratio)).align(Alignment.Center), contentScale = ContentScale.Crop)
                                        }
                                        else -> Label(g.title, Modifier.align(Alignment.Center).padding(16.dp), 20, p.sub, maxLines = 3)
                                    }
                                    if (m?.favorite == true) Label("★", Modifier.align(Alignment.TopEnd).padding(10.dp), 20, Star)
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        // the games after the focused one; a tap on a cover moves the card to it
                        LaunchedEffect(at) { runCatching { rowState.scrollToItem(0) } }
                        Box(Modifier.fillMaxWidth().height(rowH)) {
                            val rest = games.drop(at + 1)
                            LazyRow(Modifier.fillMaxSize(), state = rowState, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                itemsIndexed(rest, key = { _, x -> x.id }) { k, x ->
                                    CoverArt(
                                        remember(x.id, d.meta[x.id]?.cover) { vm.coverOf(x) }, x.title, ratio,
                                        Modifier.fillMaxHeight().clickable { idx = at + 1 + k },
                                    )
                                }
                            }
                            // the row fades out at the right edge
                            Box(Modifier.align(Alignment.CenterEnd).width(48.dp).fillMaxHeight().background(Brush.horizontalGradient(listOf(Color.Transparent, p.bg.copy(alpha = 0.9f)))))
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }
        }
    }
}
