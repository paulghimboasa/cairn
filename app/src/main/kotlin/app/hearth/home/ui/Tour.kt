package app.hearth.home.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.hearth.home.AppViewModel
import app.hearth.home.BuildConfig
import app.hearth.home.Catalog
import app.hearth.home.Dlg
import app.hearth.home.InputBus
import app.hearth.home.Installer
import app.hearth.home.Pad

private const val TOUR_STEPS = 4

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
            HintKey("L1", true)
            systems.forEachIndexed { i, sys ->
                Box(Modifier.clip(RoundedCornerShape(50)).background(if (i == sel) p.line else androidx.compose.ui.graphics.Color.Transparent).padding(horizontal = 12.dp, vertical = 7.dp)) {
                    Label(sys.name + " (" + sys.count + ")", size = 15, color = if (i == sel) p.text else p.sub, weight = if (i == sel) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
            HintKey("R1", true)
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
                                Label(g.take(1), size = 26, color = p.accent, weight = FontWeight.SemiBold)
                            }
                            SubLabel(g, size = 11, maxLines = 1)
                        } else Spacer(Modifier.fillMaxWidth().aspectRatio(0.8f))
                    }
                }
            }
        }
    }
}

@Composable
fun TourDialog(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val fr = rememberAutoFocus(vm.tourStep)
    val step = vm.tourStep.coerceIn(0, TOUR_STEPS - 1)
    val empty = vm.libraryEmpty()
    val last = step == TOUR_STEPS - 1
    val real = d.systems
        .filter { sys -> d.games[sys.id].orEmpty().isNotEmpty() }
        .take(3)
        .map { sys -> TourSystem(sys.name, d.games[sys.id].orEmpty().size, d.games[sys.id].orEmpty().take(4).map { it.title }) }
    // With fewer than two platforms there is nothing to switch between, so the tour uses the sample library
    val useDemo = empty || real.size < 2
    val tourSystems = if (useDemo) DEMO_SYSTEMS else real
    var demoSel by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        InputBus.events.collect { pad ->
            when (pad) {
                Pad.START -> vm.dialog = null
                Pad.R1 -> demoSel = (demoSel + 1) % tourSystems.size
                Pad.L1 -> demoSel = (demoSel + tourSystems.size - 1) % tourSystems.size
                else -> {}
            }
        }
    }
    TourKicker("STEP " + (step + 1) + " OF " + TOUR_STEPS)
    when (step) {
        0 -> {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Mark(56.dp)
                DTitle("Welcome to Hearth")
            }
            SubLabel(
                if (empty) "Your library is empty, so this tour uses sample games. They are not real. Hearth starts your emulators and has no games of its own. Skip any time with Start."
                else "A quick look at the four things you need. It takes under a minute, and you can skip it any time with Start.",
                size = 16, maxLines = 6,
            )
        }
        1 -> {
            DTitle("Pick a platform")
            SubLabel("This is your platform list. Press A on a platform to open its games, Y to search all your games. Add platform sets up a new one.", size = 16, maxLines = 6)
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                tourSystems.take(2).forEach { sys -> TourRow(sys.name, sys.count.toString() + " games" + if (useDemo) " - Demo" else "") }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(LocalPal.current.surface2).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                HintItems(listOf("A" to "Open", "Y" to "Search", "B" to "Library", "Start" to "Menu"), setOf("A", "Y", "B", "Start"))
            }
        }
        2 -> {
            DTitle("Inside a platform")
            SubLabel(
                "After you open a platform: L1 and R1 jump to the next one, A starts a game, Y marks a favorite and X opens the game menu for artwork, rename and emulator. Try L1 and R1 now."
                    + if (useDemo) " These are sample games." else "",
                size = 16, maxLines = 7,
            )
            Spacer(Modifier.height(10.dp))
            TourLibrary(tourSystems, useDemo, demoSel.coerceIn(0, tourSystems.size - 1), showGames = true, focusFirst = true)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(LocalPal.current.surface2).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                HintItems(listOf("A" to "Play", "X" to "Options", "Y" to "Favorite", "L1/R1" to "Platform"), setOf("A", "X", "Y", "L1", "R1"))
            }
        }
        else -> {
            if (empty) {
                DTitle("Now add your games")
                SubLabel(
                    "Put your ROMs in one folder per platform, for example " + (d.settings.romRoot.ifBlank { "Hearth/Roms" }) + "/SNES. Hearth finds them the next time it opens. Hearth does not include games.",
                    size = 16, maxLines = 8,
                )
            } else {
                DTitle("You are ready")
                SubLabel("You can replay this tour any time from Settings, Updates and info.", size = 16, maxLines = 4)
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TourRow("Settings", "Controls, artwork keys, backups and the Home app option.")
                    TourRow("A game does not start?", "Settings, Updates and info, Copy launch log.")
                    if (BuildConfig.QAM) TourRow("Quick Access Menu", "Volume, Wi-Fi and running apps. Turn it on in Settings.")
                }
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        TourDots(step)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (step == 0) CButton("Skip", { vm.dialog = null })
            if (last && empty) {
                CButton("Later", { vm.dialog = null })
                CButton("Create folders", { vm.dialog = Dlg.CreateFolder }, Modifier.focusRequester(fr), primary = true)
            } else if (last) {
                CButton("Start playing", { vm.dialog = null }, Modifier.focusRequester(fr), primary = true)
            } else {
                CButton("Next", { vm.tourStep = step + 1 }, Modifier.focusRequester(fr), primary = true)
            }
        }
    }
    if (!LocalCompact.current) {
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            HintItems(listOf("A" to if (last) "Done" else "Next", "B" to if (step > 0) "Back" else "Close", "Start" to "Skip tour"), setOf("A", "B", "Start"))
        }
    }
}

@Composable
fun TipDialog(vm: AppViewModel, tip: Dlg.Tip) {
    val d by vm.data.collectAsState()
    val fr = rememberAutoFocus()
    if (tip.kind == 0) {
        DTitle("No artwork yet")
        SubLabel("Add a free SteamGridDB or TheGamesDB key and Hearth fills in covers and banners for you. Shown once.", size = 16, maxLines = 6)
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CButton("Later", { vm.closeTip(tip) })
            CButton("Open Artwork settings", {
                vm.closeTip(tip)
                vm.settingsPage = 3 // Artwork & Metadata
                vm.open(app.hearth.home.Screen.Settings)
            }, Modifier.focusRequester(fr), primary = true)
        }
    } else {
        val name = d.systems.find { it.id == tip.systemId }?.name ?: "this platform"
        val cauldron = vm.emulatorsFor(tip.systemId).find { it.id == "cauldron" }
        val canInstall = cauldron != null && !vm.isInstalled(cauldron) && Installer.sources["cauldron"]?.repo != null
        DTitle("No emulator for $name")
        SubLabel(
            if (canInstall) "Hearth found games for $name but no emulator to start them. Cauldron is Hearth's own emulator and installs from its GitHub release. Shown once."
            else "Hearth found games for $name but no installed emulator to start them. Pick one for this platform. Shown once.",
            size = 16, maxLines = 6,
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CButton("Later", { vm.closeTip(tip) })
            if (canInstall) CButton("Install Cauldron", { vm.closeTip(tip); vm.dialog = Dlg.InstallEmulator("cauldron") }, Modifier.focusRequester(fr), primary = true)
            else CButton("Choose emulator", { vm.closeTip(tip); vm.dialog = Dlg.Emulator(tip.systemId, null) }, Modifier.focusRequester(fr), primary = true)
        }
    }
}
