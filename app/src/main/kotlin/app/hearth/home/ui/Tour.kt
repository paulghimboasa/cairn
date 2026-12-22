package app.hearth.home.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import app.hearth.home.AppViewModel
import app.hearth.home.BuildConfig
import app.hearth.home.Catalog
import app.hearth.home.Dlg
import app.hearth.home.InputBus
import app.hearth.home.Installer
import app.hearth.home.Pad
import app.hearth.home.QAM_TOUR_STEPS

private const val TOUR_STEPS = 5

@Composable
private fun TourKicker(text: String) {
    Label(text, Modifier.padding(bottom = 4.dp), 12, LocalPal.current.accent, FontWeight.SemiBold)
}

@Composable
private fun TourDots(step: Int) {
    val p = LocalPal.current
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(TOUR_STEPS) { i ->
            Box(Modifier.height(6.dp).width(if (i == step) 20.dp else 6.dp).clip(RoundedCornerShape(50)).background(if (i == step) p.accent else p.line))
        }
    }
}

@Composable
private fun TourRow(title: String, body: String) {
    val p = LocalPal.current
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.surface2).padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Label(title, size = 16, weight = FontWeight.SemiBold)
        SubLabel(body, size = 14, maxLines = 3)
    }
}

/** One platform in the tour bar: its name, how many games it has, and the titles shown as sample cards. */
private data class TourSystem(val name: String, val count: Int, val titles: List<String>)

private val DEMO_SYSTEMS = listOf(
    TourSystem("SNES", 4, listOf("Sample Quest", "Star Courier", "Moss and Lantern", "Night Drive")),
    TourSystem("GBA", 2, listOf("Tiny Tactics", "Lantern Run")),
    TourSystem("PSX", 1, listOf("Neon Harbor")),
)

/** A made-up library with three platforms and sample games, so the steps work the same on an empty library. Marked as a demo. */
@Composable
private fun TourLibrary(systems: List<TourSystem>, demo: Boolean, sel: Int, showGames: Boolean, focusFirst: Boolean) {
    val p = LocalPal.current
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.surface2).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HintKey("L1", true, dim = true)
            systems.forEachIndexed { i, sys ->
                Box(Modifier.clip(RoundedCornerShape(50)).background(if (i == sel) p.line else androidx.compose.ui.graphics.Color.Transparent).padding(horizontal = 12.dp, vertical = 7.dp)) {
                    Label(sys.name + " (" + sys.count + ")", size = 15, color = if (i == sel) LocalPal.current.text else LocalPal.current.sub, weight = if (i == sel) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
            HintKey("R1", true, dim = true)
            Spacer(Modifier.weight(1f))
            if (demo) Pill("Demo")
        }
        if (showGames) {
            val games = systems[sel].titles
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(4) { i ->
                    val g = games.getOrNull(i)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (g != null) {
                            val ring = if (focusFirst && i == 0) Modifier.border(2.dp, p.accent, RoundedCornerShape(10.dp)) else Modifier
                            Box(Modifier.fillMaxWidth().aspectRatio(0.8f).clip(RoundedCornerShape(10.dp)).background(p.surface).then(ring), contentAlignment = Alignment.Center) {
                                Label(g.take(1), size = 26, color = LocalPal.current.accent, weight = FontWeight.SemiBold)
                            }
                            SubLabel(g, size = 11, maxLines = 1)
                        } else Spacer(Modifier.fillMaxWidth().aspectRatio(0.8f))
                    }
                }
            }
        }
    }
}

/** Marks an element that the tour can ring. It only reports its place while the tour is open. */
fun Modifier.tourTarget(vm: AppViewModel, key: String): Modifier =
    if (vm.dialog !is Dlg.Tour && vm.dialog !is Dlg.QamTour) this else this.onGloballyPositioned { vm.tourTargets[key] = it.boundsInRoot() }

/**
 * The rings around [rects]: [pad] wider on every side, less when two would touch, and never past the screen edge.
 * [stroke] is the line width; half of it is drawn outside the ring.
 */
internal fun tourRings(rects: List<Rect>, pad: Float, stroke: Float, width: Float, height: Float): List<Rect> {
    var p = pad
    for (i in rects.indices) for (j in i + 1 until rects.size) {
        val a = rects[i]
        val b = rects[j]
        val gap = maxOf(a.left - b.right, b.left - a.right, maxOf(a.top - b.bottom, b.top - a.bottom))
        p = minOf(p, maxOf(0f, gap / 2 - stroke))
    }
    return rects.map { r -> Rect(maxOf(r.left - p, stroke), maxOf(r.top - p, stroke), minOf(r.right + p, width - stroke), minOf(r.bottom + p, height - stroke)) }
}

@Composable
fun TourOverlay(vm: AppViewModel, cardMod: Modifier) {
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    val fr = rememberAutoFocus(vm.tourStep)
    val step = vm.tourStep.coerceIn(0, TOUR_STEPS - 1)
    val empty = vm.libraryEmpty()
    val compact = !LocalController.current // touch wording when no controller is in use
    val last = step == TOUR_STEPS - 1
    var demoSel by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        InputBus.events.collect { pad ->
            when (pad) {
                Pad.START -> vm.endTour()
                Pad.R1 -> demoSel = (demoSel + 1) % DEMO_SYSTEMS.size
                Pad.L1 -> demoSel = (demoSel + DEMO_SYSTEMS.size - 1) % DEMO_SYSTEMS.size
                else -> {}
            }
        }
    }
    // what each card talks about: with a controller the hints, by touch the buttons
    val at = { key: String -> vm.tourTargets[key] }
    val keys = when (step) {
        1 -> listOf("tile")
        2 -> if (compact) listOf("add", "apps", "search", if (at("menu") != null) "menu" else "hint-Start")
        else listOf("add", if (at("hint-Y") != null) "hint-Y" else "search", "hint-Start")
        3 -> if (empty) emptyList() else if (compact) listOf("game") else listOf("game", "hints")
        else -> emptyList()
    }
    val dens = LocalDensity.current
    // the targets are measured on the whole window; with a simulated screen the overlay starts further in
    var origin by remember { mutableStateOf(Offset.Zero) }
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }.pointerInput(Unit) { detectTapGestures { } }) {
        val wPx = with(dens) { maxWidth.toPx() }
        val hPx = with(dens) { maxHeight.toPx() }
        val marks = keys.mapNotNull { k ->
            val r = at(k)?.translate(-origin) ?: return@mapNotNull null
            // the last hint keeps 12 units of space after it
            k to if (k == "hints") Rect(r.left, r.top, r.right - with(dens) { 12.dp.toPx() }, r.bottom) else r
        }
        val rects = marks.map { it.second }
        val rings = tourRings(rects, with(dens) { 6.dp.toPx() }, with(dens) { 2.dp.toPx() }, wPx, hPx)
        Canvas(Modifier.fillMaxSize().graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)) {
            drawRect(Color.Black.copy(alpha = 0.74f))
            val radii = marks.mapIndexed { i, m -> if (m.first == "tile" || m.first == "game") CornerRadius(14.dp.toPx()) else CornerRadius(rings[i].height / 2) }
            rings.forEachIndexed { i, r -> drawRoundRect(Color.Black, r.topLeft, r.size, radii[i], blendMode = BlendMode.Clear) }
            rings.forEachIndexed { i, r -> drawRoundRect(p.accent, r.topLeft, r.size, radii[i], style = Stroke(2.dp.toPx())) }
        }
        val cardW = minOf(360.dp, maxWidth - 24.dp)
        val cardWpx = with(dens) { cardW.toPx() }
        val edge = with(dens) { 12.dp.toPx() }
        val gapPx = with(dens) { 18.dp.toPx() }
        // the card sits next to its main element, below it when that is in the upper half. For a game it sits above the bottom bar,
        // and beside the game when there is room
        val game = marks.firstOrNull { it.first == "game" }?.second
        val anchor = if (game != null) at("bar")?.translate(-origin) else rects.firstOrNull()
        val place: Modifier = if (anchor == null) Modifier.align(Alignment.Center) else {
            val beside = game != null && game.right + gapPx + cardWpx + edge <= wPx
            val x = if (game != null && beside) game.right + gapPx else (anchor.center.x - cardWpx / 2).coerceIn(edge, maxOf(edge, wPx - cardWpx - edge))
            if (anchor.center.y < hPx / 2) Modifier.align(Alignment.TopStart).offset { IntOffset(x.toInt(), (anchor.bottom + gapPx).toInt()) }
            else Modifier.align(Alignment.BottomStart).offset { IntOffset(x.toInt(), -(hPx - anchor.top + gapPx).toInt()) }
        }
        Column(
            place.width(cardW).lift(24.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(p.solid).padding(16.dp).then(cardMod),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Label((step + 1).toString() + " OF " + TOUR_STEPS, size = 12, color = LocalPal.current.accent, weight = FontWeight.SemiBold)
                TourDots(step)
            }
            when (step) {
                0 -> {
                    Mark(48.dp)
                    DTitle("Welcome to Hearth")
                    SubLabel(
                        if (empty) "Your library is empty, so the games in this tour are samples. They are not real. Hearth starts your emulators and has no games of its own."
                        else "Five short cards show the buttons that matter. You can see this tour again in Settings, Updates and info.",
                        size = 15, maxLines = 6,
                    )
                }
                1 -> {
                    DTitle("Your platforms")
                    SubLabel(
                        if (empty || marks.isEmpty()) "Each platform you add is listed on this screen with its game count. Open one to see its games."
                        else "Each row is a platform with its game count. " + (if (compact) "Tap one" else "Press A on one") + " to open its games.",
                        size = 15, maxLines = 6,
                    )
                }
                2 -> {
                    DTitle("Search and menu")
                    SubLabel(
                        if (compact) "The marked buttons open your apps, search every platform and open the menu with Settings. Add platform sets up a new one."
                        else "Y searches every platform at once. Start opens the menu with Settings and the app switcher. Add platform sets up a new one.",
                        size = 15, maxLines = 6,
                    )
                }
                3 -> {
                    DTitle("A game")
                    SubLabel(
                        if (compact) "Tap a game to play it. Hold it for its menu: artwork, rename and emulator."
                        else "A plays it. X opens its menu: artwork, rename and emulator. Y marks a favorite. L1 and R1 jump to the next platform.",
                        size = 15, maxLines = 7,
                    )
                    if (empty) TourLibrary(DEMO_SYSTEMS, true, demoSel, showGames = true, focusFirst = true)
                }
                else -> {
                    if (empty) {
                        DTitle("Now add your games")
                        SubLabel(
                            "Put your ROMs in one folder per platform, for example " + (d.settings.romRoot.ifBlank { "Hearth/Roms" }) + "/SNES. Hearth finds them the next time it opens. Hearth does not include games.",
                            size = 15, maxLines = 8,
                        )
                    } else {
                        DTitle("You are set")
                        SubLabel("Settings has the rest. If a game does not start, Settings, Updates and info has Copy launch log, and the tour can be replayed there.", size = 15, maxLines = 6)
                        if (BuildConfig.QAM) SubLabel("The Quick Access Menu has volume, Wi-Fi and running apps. Turn it on in Settings.", size = 15, maxLines = 3)
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                if (step == 0) CButton("Skip", { vm.endTour() }) else CButton(if (last && empty) "Later" else "Back", { if (last && empty) vm.endTour() else vm.tourGo(step - 1) })
                when {
                    step == 0 -> CButton("Start the tour", { vm.tourGo(1) }, Modifier.focusRequester(fr), primary = true)
                    last && empty -> CButton("Create folders", { vm.endTour(); vm.dialog = Dlg.CreateFolder }, Modifier.focusRequester(fr), primary = true)
                    last -> CButton("Start playing", { vm.endTour() }, Modifier.focusRequester(fr), primary = true)
                    else -> CButton("Next", { vm.tourGo(step + 1) }, Modifier.focusRequester(fr), primary = true)
                }
            }
        }
    }
}

/**
 * The tour of the Quick Access Menu, in the style of the first tour: the screen is dimmed and a ring marks what each card explains.
 * The view model opens the menu on the right tab for each step. Start skips it, B steps back.
 */
@Composable
fun QamTourOverlay(vm: AppViewModel, cardMod: Modifier) {
    val p = LocalPal.current
    val fr = rememberAutoFocus(vm.qamTourStep)
    val step = vm.qamTourStep.coerceIn(0, QAM_TOUR_STEPS - 1)
    val last = step == QAM_TOUR_STEPS - 1
    val touch = !LocalController.current
    val upright = LocalUpright.current
    LaunchedEffect(Unit) { InputBus.events.collect { pad -> if (pad == Pad.START) vm.endQamTour() } }
    val key = when (step) { 0 -> "qam-edge"; 1 -> "qam-rail"; 2, 3 -> "qam-content"; else -> null }
    val dens = LocalDensity.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }.pointerInput(Unit) { detectTapGestures { } }) {
        val wPx = with(dens) { maxWidth.toPx() }
        val hPx = with(dens) { maxHeight.toPx() }
        // the menu's targets only count while it is open, so a ring never stays on a place that was left
        val target = key?.let { k -> vm.tourTargets[k]?.takeIf { k == "qam-edge" || vm.qam }?.translate(-origin) }
        val rings = if (target != null) tourRings(listOf(target), with(dens) { 6.dp.toPx() }, with(dens) { 2.dp.toPx() }, wPx, hPx) else emptyList()
        Canvas(Modifier.fillMaxSize().graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)) {
            drawRect(Color.Black.copy(alpha = if (vm.qam) 0.55f else 0.74f))
            rings.forEach { r ->
                val radius = CornerRadius(if (key == "qam-content") 14.dp.toPx() else minOf(r.width, r.height) / 2)
                drawRoundRect(Color.Black, r.topLeft, r.size, radius, blendMode = BlendMode.Clear)
                drawRoundRect(p.accent, r.topLeft, r.size, radius, style = Stroke(2.dp.toPx()))
            }
        }
        val cardW = minOf(340.dp, maxWidth - 24.dp)
        val cardWpx = with(dens) { cardW.toPx() }
        val edge = with(dens) { 12.dp.toPx() }
        val gap = with(dens) { 18.dp.toPx() }
        // beside what is marked, on the side with room; held upright the menu fills the lower part, so the card goes to the top
        val place: Modifier = when {
            target == null -> Modifier.align(Alignment.Center)
            upright && vm.qam -> Modifier.align(Alignment.TopCenter).padding(top = 16.dp)
            else -> {
                val x = (target.left - gap - cardWpx).coerceIn(edge, maxOf(edge, wPx - cardWpx - edge))
                Modifier.align(Alignment.CenterStart).offset { IntOffset(x.toInt(), 0) }
            }
        }
        Column(
            place.width(cardW).lift(24.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(p.solid).padding(16.dp).then(cardMod),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Label("MENU " + (step + 1) + " OF " + QAM_TOUR_STEPS, size = 12, color = LocalPal.current.accent, weight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    repeat(QAM_TOUR_STEPS) { i ->
                        Box(Modifier.height(6.dp).width(if (i == step) 20.dp else 6.dp).clip(RoundedCornerShape(50)).background(if (i == step) p.accent else p.line))
                    }
                }
            }
            when (step) {
                0 -> {
                    DTitle("The Quick Access Menu")
                    SubLabel(
                        if (touch) "Swipe in from the marked part of the right edge to open it. The rest of the edge still goes back."
                        else "Select opens it on every Hearth screen. By touch, swipe in from the marked part of the right edge.",
                        size = 15, maxLines = 6,
                    )
                }
                1 -> {
                    DTitle("The tabs")
                    SubLabel(
                        if (touch) "Each round button is a tab. Tap one to switch."
                        else "Each round button is a tab. Move to them with the D-pad and press A, or B to get back to them from a list.",
                        size = 15, maxLines = 6,
                    )
                }
                2 -> {
                    DTitle("Quick settings")
                    SubLabel("Volume, brightness, Wi-Fi, Bluetooth, rotation lock and the theme, without leaving the screen you are on.", size = 15, maxLines = 6)
                }
                3 -> {
                    DTitle("This game")
                    SubLabel("Options for the game you have focused. On the platform list this tab has the platform's settings instead.", size = 15, maxLines = 6)
                }
                else -> {
                    DTitle("Closing it")
                    SubLabel(
                        (if (touch) "Tap outside the menu to close it." else "B closes it, or Select again.") +
                            " You can see this tour again in Settings, Controls.",
                        size = 15, maxLines = 6,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                if (step == 0) CButton("Skip", { vm.endQamTour() }) else CButton("Back", { vm.qamTourGo(step - 1) })
                if (last) CButton("Done", { vm.endQamTour() }, Modifier.focusRequester(fr), primary = true)
                else CButton("Next", { vm.qamTourGo(step + 1) }, Modifier.focusRequester(fr), primary = true)
            }
        }
    }
}

/** A one-time tip: a small banner over the bottom of the screen, like the tour's cards, not a dialog. */
@Composable
fun TipBanner(vm: AppViewModel, tip: Dlg.Tip, cardMod: Modifier) {
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    val fr = rememberAutoFocus()
    val compact = LocalCompact.current && !LocalController.current
    val title: String
    val body: String
    val actionLabel: String
    val action: () -> Unit
    if (tip.kind == 0) {
        title = "Better covers and backgrounds"
        body = "A free SteamGridDB or TheGamesDB key lets Hearth fill in covers and banners for you."
        actionLabel = "Add a key"
        action = {
            vm.closeTip(tip)
            vm.settingsPage = 3 // Artwork & Metadata
            vm.open(app.hearth.home.Screen.Settings)
        }
    } else {
        val name = d.systems.find { it.id == tip.systemId }?.name ?: "this platform"
        val cauldron = vm.emulatorsFor(tip.systemId).find { it.id == "cauldron" }
        val canInstall = cauldron != null && !vm.isInstalled(cauldron) && Installer.sources["cauldron"]?.repo != null
        title = "No emulator for $name"
        body = if (canInstall) "Hearth found games for $name but nothing to start them. Cauldron is Hearth's own emulator." else "Hearth found games for $name but no installed emulator to start them."
        actionLabel = if (canInstall) "Install Cauldron" else "Choose emulator"
        action = {
            vm.closeTip(tip)
            vm.dialog = if (canInstall) Dlg.InstallEmulator("cauldron") else Dlg.Emulator(tip.systemId, null)
        }
    }
    Box(Modifier.fillMaxSize()) {
        Row(
            Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, bottom = if (compact) 96.dp else 72.dp).widthIn(max = 640.dp)
                .lift(16.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(p.surface2).padding(horizontal = 16.dp, vertical = 12.dp).then(cardMod),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Label(title, size = 16, weight = FontWeight.SemiBold)
                SubLabel(body, size = 14, maxLines = 3)
            }
            CButton("Later", { vm.closeTip(tip) })
            CButton(actionLabel, action, Modifier.focusRequester(fr), primary = true)
        }
    }
}
