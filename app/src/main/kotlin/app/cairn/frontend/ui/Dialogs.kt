package app.cairn.frontend.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cairn.frontend.AppViewModel
import app.cairn.frontend.CoverCandidate
import app.cairn.frontend.Dlg
import app.cairn.frontend.EmulatorDef
import app.cairn.frontend.GameEntry
import app.cairn.frontend.LaunchKind
import app.cairn.frontend.Scrapers
import app.cairn.frontend.Catalog
import coil.compose.AsyncImage

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class, ExperimentalLayoutApi::class)
@Composable
fun DialogHost(vm: AppViewModel) {
    val dlg = vm.dialog ?: return
    val p = LocalPal.current
    val dialogFr = remember { FocusRequester() }
    var hasFocus by remember { mutableStateOf(false) }
    // Whatever was focused before may vanish when the dialog changes, and Android then hands focus to the screen below.
    // If nothing inside the dialog has focus a moment later, pull it in.
    LaunchedEffect(dlg) {
        for (w in longArrayOf(200, 250, 500, 800)) {
            kotlinx.coroutines.delay(w)
            if (!hasFocus) runCatching { dialogFr.requestFocus() }
        }
    }
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { if (dlg is Dlg.SetupSystem) vm.cancelSetup(dlg.systemId) else vm.dialog = null },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.fillMaxWidth(0.94f).widthIn(max = if (dlg is Dlg.Cover) 720.dp else 520.dp)
                .lift(24.dp, RoundedCornerShape(20.dp)).clip(RoundedCornerShape(20.dp)).background(p.surface).padding(20.dp)
                .pointerInput(Unit) { detectTapGestures { } }
                // keeps the controller inside the dialog
                .focusProperties { exit = { FocusRequester.Cancel } }
                .focusRequester(dialogFr)
                .onFocusChanged { hasFocus = it.hasFocus }
                .focusGroup(),
        ) {
            when (dlg) {
                is Dlg.GameMenu -> GameMenu(vm, dlg.game)
                is Dlg.Cover -> CoverDialog(vm, dlg.game)
                is Dlg.Confirm -> ConfirmDialog(vm, dlg)
                is Dlg.Emulator -> EmulatorDialog(vm, dlg)
                is Dlg.AddSystem -> AddSystemDialog(vm)
                is Dlg.SetupSystem -> SetupSystemDialog(vm, dlg.systemId)
                is Dlg.Text -> TextDialog(vm, dlg.title, dlg.initial, dlg.secret, false) { dlg.onOk(it) }
                is Dlg.Info -> InfoDialog(vm, dlg)
                is Dlg.LaunchMethod -> LaunchMethodDialog(vm, dlg)
                is Dlg.LaunchHelp -> LaunchHelpDialog(vm, dlg)
                is Dlg.Pick -> PickDialog(vm, dlg)
                is Dlg.AddPcGame -> TextDialog(vm, "Add a PC game (title,steam app id)", "", false, false) { v ->
                    val title = v.substringBefore(',').trim()
                    val id = v.substringAfter(',', "").trim()
                    if (title.isBlank() || id.toIntOrNull() == null) vm.say("Write it as Title,12345") else vm.addPcGame(title, id)
                }
            }
        }
    }
}

@Composable
private fun DTitle(text: String) {
    Label(text, Modifier.padding(bottom = 10.dp), 22, weight = FontWeight.SemiBold, maxLines = 2)
}

@Composable
private fun GameMenu(vm: AppViewModel, g: GameEntry) {
    val d by vm.data.collectAsState()
    val fr = rememberAutoFocus()
    val m = d.meta[g.id]
    val emu = vm.emulatorFor(g)
    DTitle(g.title)
    Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        SettingRow("Play", modifier = Modifier.focusRequester(fr)) { vm.dialog = null; vm.play(g) }
        SettingRow("Resync artwork", "Fetch cover, background art or details again") {
            vm.dialog = Dlg.Pick("Resync " + g.title, listOf("Covers only", "Details only", "Covers and details"), -1) { i -> vm.resyncGame(g, if (i == 0) 0 else if (i == 1) 1 else 2) }
        }
        SettingRow(if (m?.favorite == true) "Remove from favorites" else "Add to favorites") { vm.toggleFavorite(g); vm.dialog = null }
        SettingRow("Rename", if (m?.titleOverride != null) "Shown as you named it. Also used to find artwork" else "Also used to find artwork") {
            val orig = d.games[g.systemId].orEmpty().find { it.id == g.id }?.title ?: g.title
            vm.dialog = Dlg.Text("Name of the game (empty restores \"$orig\")", g.title) { v -> vm.renameGame(g, v) }
        }
        SettingRow("Cover art") { vm.dialog = Dlg.Cover(g) }
        SettingRow("Launch method", "Now: " + vm.methodOf(g).label + ". Change it if the game does not start") { vm.dialog = Dlg.LaunchMethod(g, g.systemId) }
        if (d.settings.perGameEmulator) {
            SettingRow("Emulator", if (m?.emulatorId == null) "Platform default" else null, emu?.name) { vm.dialog = Dlg.Emulator(g.systemId, g.id) }
        }
        if (emu != null && (emu.kind == LaunchKind.LEARNED || emu.kind == LaunchKind.SHORTCUT)) {
            SettingRow("Pin a launch shortcut", if (m?.learned != null) "Already saved" else "Opens the emulator so you can pin one for this game") { vm.teachShortcut(g) }
        }
        SettingRow(if (m?.hidden == true) "Show again" else "Hide this game") { vm.setHidden(g, m?.hidden != true); vm.dialog = null }
    }
}

@Composable
private fun LaunchMethodDialog(vm: AppViewModel, m: Dlg.LaunchMethod) {
    val d by vm.data.collectAsState()
    val fr = rememberAutoFocus()
    val g = m.game
    val list = if (g != null) vm.variantsFor(g) else vm.variantsForSystem(m.systemId)
    val cur = if (g != null) d.meta[g.id]?.launchVariant else vm.systemCfg(m.systemId)?.launchVariant
    val curId = list.find { it.id == cur }?.id ?: list.first().id
    DTitle(if (g != null) "Launch method for this game" else "Launch method for this platform")
    SubLabel(
        if (g != null) "If the game only opens the emulator, try another method. Picking one starts the game right away." else "Used for every game of this platform unless a game has its own.",
        size = 15, maxLines = 3,
    )
    Spacer(Modifier.height(8.dp))
    LazyColumn(Modifier.heightIn(max = 320.dp)) {
        if (g != null) item { SettingRow("Use the platform's method", null, if (cur == null) "Selected" else null, Modifier.focusRequester(fr)) { vm.setGameVariant(g, null); vm.dialog = null } }
        items(list, key = { it.id }) { v ->
            SettingRow(v.label, v.hint, if (curId == v.id && (g == null || cur != null)) "Selected" else null, if (g == null && v.id == list.first().id) Modifier.focusRequester(fr) else Modifier) {
                vm.dialog = null
                if (g != null) { vm.setGameVariant(g, v.id); vm.play(g, v.id) } else { vm.setSystemVariant(m.systemId, v.id); vm.say("Saved: " + v.label) }
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    CButton("Close", { vm.dialog = null })
}

/** The drop-down list: the current entry has the focus, A picks, B closes. */
@Composable
private fun PickDialog(vm: AppViewModel, pick: Dlg.Pick) {
    val fr = rememberAutoFocus()
    DTitle(pick.title)
    LazyColumn(Modifier.heightIn(max = 360.dp)) {
        itemsIndexed(pick.options) { i, name ->
            SettingRow(name, null, if (i == pick.selected) "✓" else null, if (i == pick.selected.coerceIn(0, pick.options.lastIndex)) Modifier.focusRequester(fr) else Modifier) {
                vm.dialog = null
                pick.onPick(i)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LaunchHelpDialog(vm: AppViewModel, h: Dlg.LaunchHelp) {
    val fr = rememberAutoFocus()
    DTitle("The game did not start")
    Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
        SubLabel(h.message, size = 16, maxLines = 10)
        Spacer(Modifier.height(6.dp))
        SubLabel("Method tried: " + h.method, size = 15, maxLines = 2)
    }
    Spacer(Modifier.height(14.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CButton("Try next method", { vm.tryNextMethod(h.game) }, Modifier.focusRequester(fr), primary = true)
        CButton("Choose method", { vm.dialog = Dlg.LaunchMethod(h.game, h.game.systemId) })
        CButton("Close", { vm.dialog = null })
    }
}

@Composable
private fun ConfirmDialog(vm: AppViewModel, c: Dlg.Confirm) {
    val fr = rememberAutoFocus()
    DTitle(c.title)
    Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) { SubLabel(c.message, size = 16, maxLines = 30) }
    Spacer(Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CButton("Cancel", { vm.dialog = null }, Modifier.focusRequester(fr))
        CButton("Confirm", { vm.dialog = null; c.action() }, primary = !c.danger, danger = c.danger)
    }
}

@Composable
private fun InfoDialog(vm: AppViewModel, i: Dlg.Info) {
    val fr = rememberAutoFocus()
    DTitle(i.title)
    Column(Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState())) { SubLabel(i.body, size = 16, maxLines = 60) }
    Spacer(Modifier.height(16.dp))
    CButton("Close", { vm.dialog = null }, Modifier.focusRequester(fr), primary = true)
}

@Composable
private fun TextDialog(vm: AppViewModel, title: String, initial: String, secret: Boolean, singleLine: Boolean, onOk: (String) -> Unit) {
    val p = LocalPal.current
    val fr = rememberAutoFocus()
    var text by remember { mutableStateOf(initial) }
    DTitle(title)
    Box(Modifier.fillMaxWidth().lift(2.dp, RoundedCornerShape(10.dp)).clip(RoundedCornerShape(10.dp)).background(p.surface2).padding(12.dp)) {
        BasicTextField(
            value = text, onValueChange = { text = it },
            textStyle = TextStyle(color = p.text, fontSize = 16.sp),
            cursorBrush = SolidColor(p.accent),
            singleLine = singleLine,
            visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
            modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp, max = 160.dp).focusRequester(fr),
        )
    }
    Spacer(Modifier.height(14.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CButton("Cancel", { vm.dialog = null })
        CButton("Save", { vm.dialog = null; onOk(text) }, primary = true)
    }
}

@Composable
private fun EmulatorDialog(vm: AppViewModel, e: Dlg.Emulator) {
    val d by vm.data.collectAsState()
    val fr = rememberAutoFocus()
    val rec = vm.emulatorsFor(e.systemId)
    val rest = vm.allEmulators().filter { a -> rec.none { it.id == a.id } }
    val current = if (e.gameId != null) d.meta[e.gameId]?.emulatorId else vm.systemCfg(e.systemId)?.emulatorId
    fun pick(id: String?) {
        if (e.gameId != null) {
            vm.editMeta(e.gameId) { it.copy(emulatorId = id) }
        } else if (id != null) {
            // the old launch command belonged to the old emulator
            vm.updateSystem(e.systemId) { it.copy(emulatorId = id, customLaunch = null) }
        }
        vm.dialog = null
    }
    DTitle(if (e.gameId != null) "Emulator for this game" else "Emulator for this platform")
    LazyColumn(Modifier.heightIn(max = 340.dp)) {
        if (e.gameId != null) item { SettingRow("Use the platform's emulator", null, if (current == null) "Selected" else null, Modifier.focusRequester(fr)) { pick(null) } }
        items(rec, key = { it.id }) { emu -> EmuRow(vm, emu, current) { pick(emu.id) } }
        if (rest.isNotEmpty()) item { SectionTitle("Other emulators") }
        items(rest, key = { "r" + it.id }) { emu -> EmuRow(vm, emu, current) { pick(emu.id) } }
    }
    Spacer(Modifier.height(10.dp))
    CButton("Close", { vm.dialog = null }, if (e.gameId == null) Modifier.focusRequester(fr) else Modifier)
}

@Composable
private fun EmuRow(vm: AppViewModel, emu: EmulatorDef, current: String?, onPick: () -> Unit) {
    val installed = vm.isInstalled(emu)
    SettingRow(emu.name, if (installed) "Installed" else "Not installed", if (current == emu.id) "Selected" else null, onClick = onPick)
}

@Composable
private fun AddSystemDialog(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val fr = rememberAutoFocus()
    val free = Catalog.systems.filter { s -> d.systems.none { it.id == s.id } }
    DTitle("Add a platform")
    if (free.isEmpty()) SubLabel("Every platform is already added.")
    LazyColumn(Modifier.heightIn(max = 340.dp)) {
        itemsIndexedSimple(free, fr) { s -> vm.addSystem(s); vm.dialog = Dlg.SetupSystem(s.id) }
    }
    Spacer(Modifier.height(10.dp))
    CButton("Close", { vm.dialog = null })
}

/**
 * Shown right after a platform is added: pick the ROM folder and the emulator in one place.
 * OK keeps the platform and starts fetching artwork, Cancel (or B) forgets it again.
 */
@Composable
private fun SetupSystemDialog(vm: AppViewModel, id: String) {
    val d by vm.data.collectAsState()
    val fr = rememberAutoFocus()
    val sys = d.systems.find { it.id == id }
    if (sys == null) { vm.dialog = null; return }
    val rec = vm.emulatorsFor(id)
    val isPc = id == "pc"
    val folderOk = sys.folder.isNotBlank() && java.io.File(sys.folder).let { it.isDirectory && it.canRead() }
    DTitle("Set up " + sys.name)
    // the body scrolls inside what the screen allows, so OK and Cancel stay reachable in landscape
    val screenH = with(androidx.compose.ui.platform.LocalDensity.current) { androidx.compose.ui.platform.LocalWindowInfo.current.containerSize.height.toDp() }
    val bodyMax = (screenH.value * 0.78f - 150f).coerceIn(110f, 380f).dp
    LazyColumn(Modifier.heightIn(max = bodyMax)) {
        item { SectionTitle("Cover format") }
        item {
            val shapes = listOf("2:3", "3:4", "1:1", "16:9")
            DropRow(vm, "Cover format", "2:3 is the usual box art shape. Changeable later in the platform's settings", shapes, shapes.indexOf(sys.artRatio).coerceAtLeast(0)) { i -> vm.updateSystem(id) { it.copy(artRatio = shapes[i]) } }
        }
        item { SectionTitle(if (isPc) "GameNative export folder" else "Where are the games?") }
        item {
            SettingRow(
                if (sys.folder.isBlank()) "Choose a folder" else sys.folder,
                if (isPc) "The folder GameNative's frontend export writes to" else if (folderOk) "Folder found. Press to change it." else "Pick the folder that holds the " + sys.name + " games",
                if (folderOk) "✓" else null, Modifier.focusRequester(fr),
            ) {
                vm.pickFolder?.invoke { path ->
                    vm.updateSystem(id) { it.copy(folder = path) }
                    vm.syncSystem(id)
                }
            }
        }
        item { SectionTitle("Emulator") }
        items(rec, key = { it.id }) { emu ->
            EmuRow(vm, emu, sys.emulatorId) { vm.updateSystem(id) { it.copy(emulatorId = emu.id, customLaunch = null) } }
        }
        item { SettingRow("More emulators", "Show every emulator Cairn knows") { vm.dialog = Dlg.Emulator(id, null) } }
    }
    Spacer(Modifier.height(8.dp))
    SubLabel("OK keeps the platform and fetches covers in the background. Cancel (B) removes it.", size = 13, maxLines = 2)
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CButton("✓  OK", { vm.finishSetup(id) }, primary = true)
        CButton("Cancel", { vm.cancelSetup(id) })
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.itemsIndexedSimple(
    list: List<app.cairn.frontend.SystemDef>, fr: FocusRequester, onPick: (app.cairn.frontend.SystemDef) -> Unit,
) {
    list.forEachIndexed { i, s ->
        item(key = s.id) {
            SettingRow(s.name, s.exts.take(5).joinToString(" ") { "." + it }, modifier = if (i == 0) Modifier.focusRequester(fr) else Modifier) { onPick(s) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoverDialog(vm: AppViewModel, g: GameEntry) {
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    val scrapers = Scrapers.all
    var tab by remember { mutableStateOf(d.settings.scraper.coerceIn(0, scrapers.size - 1)) }
    var results by remember { mutableStateOf<Map<Int, Result<List<CoverCandidate>>>>(emptyMap()) }
    var shown by remember(tab) { mutableStateOf(10) }
    val fr = rememberAutoFocus()
    val ratio = vm.systemCfg(g.systemId)?.artRatio ?: "3:4"

    LaunchedEffect(tab) {
        if (!results.containsKey(tab)) {
            val r = vm.fetchCovers(g, scrapers[tab])
            results = results + (tab to r)
        }
    }

    DTitle("Cover for " + g.title)
    Segmented(scrapers.map { it.name }, tab, { tab = it }, focus = fr)
    Spacer(Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CButton("Upload my own", { vm.dialog = null; vm.pickImage?.invoke { uri -> vm.setCoverFromUri(g, uri) } })
        if (vm.coverOf(g) != null) CButton("Remove cover", { vm.clearCover(g); vm.dialog = null }, danger = true)
        CButton("Close", { vm.dialog = null })
    }
    Spacer(Modifier.height(10.dp))
    val r = results[tab]
    when {
        r == null -> SubLabel("Searching " + scrapers[tab].name + "…", size = 16)
        r.isFailure -> {
            val msg = r.exceptionOrNull()?.message ?: "Something went wrong"
            SubLabel(if (msg == "No API key") "Add your " + scrapers[tab].name + " API key in Settings, Artwork." else msg, size = 16, maxLines = 3)
        }
        else -> {
            val all = r.getOrNull().orEmpty()
            if (all.isEmpty()) {
                SubLabel("No covers found for this title.", size = 16)
            } else {
                val visible = all.take(shown)
                LazyVerticalGrid(
                    GridCells.Adaptive(if (ratio == "16:9") 200.dp else 110.dp), Modifier.heightIn(max = 300.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(visible) { i, c ->
                        FocusBox({ vm.setCoverFromUrl(g, c.url); vm.dialog = null }, Modifier, RoundedCornerShape(10.dp)) {
                            Box(Modifier.padding(4.dp)) {
                                AsyncImage(
                                    model = c.thumb, contentDescription = "Cover " + (i + 1), contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().aspectRatioFor(ratio).clip(RoundedCornerShape(8.dp)).background(p.surface2),
                                )
                            }
                        }
                    }
                    if (shown < all.size) item { CButton("Load more", { shown += 10 }) }
                }
            }
        }
    }
}

private fun Modifier.aspectRatioFor(r: String): Modifier = this.then(Modifier.aspectRatio(ratioValue(r)))
