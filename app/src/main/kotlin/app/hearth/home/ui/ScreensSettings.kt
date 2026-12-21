package app.hearth.home.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.hearth.home.AppViewModel
import app.hearth.home.Backup
import app.hearth.home.BuildConfig
import app.hearth.home.Catalog
import app.hearth.home.Dlg
import app.hearth.home.Sounds
import app.hearth.home.EmulatorDef
import app.hearth.home.LaunchKind
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import app.hearth.home.Pad
import app.hearth.home.Screen
import kotlin.math.roundToInt
import app.hearth.home.ThemeMode
import app.hearth.home.Updater

private val groups = listOf(
    "Look" to listOf("Appearance", "Layout"),
    "Library" to listOf("Platforms", "Artwork & Metadata"),
    "Device" to listOf("Emulators", "Controls"),
    "Data" to listOf("Backup and import"),
    "About" to listOf("Updates and info"),
)
private val pageNames: List<String> = groups.flatMap { it.second }

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val p = LocalPal.current
    val focus = LocalFocusManager.current
    val fr = rememberAutoFocus()
    val page = vm.settingsPage.coerceIn(0, pageNames.size - 1)

    PadEffect(vm) {
        when (it) {
            Pad.L1 -> vm.settingsPage = (page + pageNames.size - 1) % pageNames.size
            Pad.R1 -> vm.settingsPage = (page + 1) % pageNames.size
            else -> {}
        }
    }

    val compact = LocalCompact.current
    androidx.compose.runtime.LaunchedEffect(Unit) { vm.settingsDetail = false }
    // When a setting changes, its row can be rebuilt and the focus falls back to the first entry of the page list. Without this guard that entry switched the page to Appearance.
    val bodyLost = remember { LongArray(2) }

    @Composable
    fun NavList(mod: Modifier) {
        LazyColumn(mod, contentPadding = PaddingValues(bottom = 12.dp)) {
            var n = 0
            groups.forEach { (g, items) ->
                item { SectionTitle(g) }
                items.forEach { name ->
                    val idx = n++
                    item {
                        FocusBox(
                            { vm.settingsPage = idx; if (compact) vm.settingsDetail = true else focus.moveFocus(FocusDirection.Right) },
                            (if (idx == page) Modifier.focusRequester(fr) else Modifier).fillMaxWidth().heightIn(min = 48.dp),
                            selected = !compact && idx == page,
                            contentAlignment = Alignment.CenterStart,
                            onFocus = {
                                val now = System.currentTimeMillis()
                                // a dialog (drop-down, slider...) that just closed hands the focus back: it must not switch the page
                                if (idx != page && !compact && (now - bodyLost[0] < 400 || vm.dialog != null || now - vm.dialogClosedAt < 900)) {
                                    // focus was pushed out of the page: take it back to the selected entry
                                    bodyLost[0] = 0
                                    runCatching { fr.requestFocus() }
                                } else vm.settingsPage = idx
                            },
                        ) {
                            Label(name, Modifier.padding(horizontal = 14.dp, vertical = 12.dp), 17, if (!compact && idx == page) LocalPal.current.accent else LocalPal.current.text)
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun PageBody() {
        Box(
            Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).background(p.surface.copy(alpha = 0.5f))
                .onFocusChanged { st ->
                    if (st.hasFocus) bodyLost[1] = 1L
                    else if (bodyLost[1] == 1L) { bodyLost[1] = 0L; bodyLost[0] = System.currentTimeMillis() }
                },
        ) {
            when (page) {
                0 -> AppearancePage(vm)
                1 -> LayoutPage(vm)
                2 -> PlatformsPage(vm)
                3 -> ArtworkPage(vm)
                4 -> EmulatorsPage(vm)
                5 -> ControlsPage(vm)
                6 -> BackupPage(vm)
                else -> AboutPage(vm)
            }
        }
    }

    val title = if (compact && vm.settingsDetail) pageNames[page] else "Settings"
    Frame(title, listOf("A" to "Select", "B" to "Back", "L1/R1" to "Page")) {
        if (compact) {
            // narrow screen: the page list first, then the chosen page on its own
            Box(Modifier.fillMaxSize().padding(horizontal = sidePad())) {
                if (vm.settingsDetail) PageBody() else NavList(Modifier.fillMaxSize())
            }
        } else {
            Row(Modifier.fillMaxSize().padding(horizontal = sidePad()), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                NavList(Modifier.width(230.dp).fillMaxHeight())
                Box(Modifier.weight(1f).fillMaxHeight()) { PageBody() }
            }
        }
    }
}

/** A note that the controller can stop on, so a long text at the end of a page can always be scrolled into view and read. */
@Composable
private fun Note(text: String) {
    FocusBox({}, Modifier.fillMaxWidth().padding(horizontal = 4.dp), RoundedCornerShape(12.dp), background = null) {
        SubLabel(text, Modifier.padding(horizontal = 10.dp, vertical = 8.dp), 14, 5)
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun Page(content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    // the list fades out at its top and bottom edge, so rows do not end in a hard cut. A focused row is scrolled in past the fade.
    val fade = with(androidx.compose.ui.platform.LocalDensity.current) { 34.dp.toPx() }
    val spec = remember(fade) {
        object : androidx.compose.foundation.gestures.BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                val end = offset + size
                return when {
                    size + 2 * fade > containerSize -> offset
                    offset < fade -> offset - fade
                    end > containerSize - fade -> end - (containerSize - fade)
                    else -> 0f
                }
            }
        }
    }
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides spec) {
    LazyColumn(
        Modifier.fillMaxSize()
            .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val f = 28.dp.toPx().coerceAtMost(size.height / 4)
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black), 0f, f), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
                drawRect(Brush.verticalGradient(listOf(Color.Black, Color.Transparent), size.height - f, size.height), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
            },
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp), content = content,
    )
    }
}




@Composable
private fun LayoutPage(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val s = d.settings
    val view = listOf("List", "Grid")
    Page {
        item { SectionTitle("Views") }
        item { ChoiceRow("Platforms", null, view, if (s.platformGrid) 1 else 0) { i -> vm.set { x -> x.copy(platformGrid = i == 1) } } }
        item {
            ChoiceRow("Games", "The button in the bottom bar switches between them", listOf("List", "Grid", "Cards"), if (s.gameCards) 2 else if (s.gameGrid) 1 else 0) { i ->
                vm.set { x -> x.copy(gameGrid = i == 1, gameCards = i == 2) }
            }
        }
        item { ChoiceRow("Apps", null, view, if (s.appsGrid) 1 else 0) { i -> vm.set { x -> x.copy(appsGrid = i == 1) } } }
        item {
            DropRow(vm, "Game screen style", "Classic shows lists, grids and cards. Showcase shows a large background picture and a row of covers. Showcase looks best with a SteamGridDB key", listOf("Classic", "Showcase"), s.gameStyle.coerceIn(0, 1)) { i -> vm.set { x -> x.copy(gameStyle = i) } }
        }
        if (s.gameStyle == 1) {
            item { SectionTitle("Showcase") }
            item { ToggleRow("Open game page first", "A on a game opens its page. Turn off to start the game directly. Hold A for the game menu. Classic always starts the game", s.gamePageFirst) { v -> vm.set { x -> x.copy(gamePageFirst = v) } } }
        }
        item { SectionTitle("Size and order") }
        item { ChoiceRow("Sort games by", null, listOf("Name", "Last played", "Most played"), s.sort) { i -> vm.set { x -> x.copy(sort = i) } } }
        item { ToggleRow("Clean up game names", "Hides tags such as (USA) and [!]", s.cleanNames) { v -> vm.set { x -> x.copy(cleanNames = v) }; vm.rescan() } }
        item { SectionTitle("Platform list") }
        item { ToggleRow("Show Favorites", "The Favorites entry on the platform chooser. Your favorites are kept when it is hidden", s.showFavorites) { v -> vm.set { x -> x.copy(showFavorites = v) } } }
        item { ToggleRow("Show Recent", "The Recent entry on the platform chooser", s.showRecent) { v -> vm.set { x -> x.copy(showRecent = v) } } }
        item { SettingRow("Order of platforms", "Also the order of L1 and R1 in a platform", "Change") { vm.reorderMode = true; vm.showPlatforms() } }
        item {
            val shapes = listOf("2:3", "3:4", "1:1", "16:9")
            DropRow(vm, "Favorites and Recent cover shape", "One shape for the grid and card views of these lists. The list view keeps each platform's own shape", shapes, shapes.indexOf(s.favCoverShape).coerceAtLeast(0)) { i -> vm.set { x -> x.copy(favCoverShape = shapes[i]) } }
        }
        item { SectionTitle("Start and home") }
        item {
            DropRow(vm, "Start screen", "B switches between the two screens. The Library shows the last platform you started a game from, or the top platform after Hearth was closed", listOf("Systems", "Library"), s.startScreen.coerceIn(0, 1)) { i -> vm.set { x -> x.copy(startScreen = i) } }
        }
        item { SettingRow("Home app", if (vm.isHome()) "Hearth is your home app" else "Make Hearth start when you press Home", "Open") { vm.openHomeSettings() } }
        item { ToggleRow("Return to the last game", "Pressing Home takes you back to the game you played last. Everywhere else the list keeps the game you had selected", s.returnToGame) { v -> vm.set { x -> x.copy(returnToGame = v) } } }
        item { SectionTitle("Motion") }
        item { ToggleRow("Animations", "Short and simple. Turn off for instant changes", s.animations) { v -> vm.set { x -> x.copy(animations = v) } } }
        item { SectionTitle("Sound") }
        item { ToggleRow("Interface sounds", "Soft ticks when you move, select or go back. They follow your system volume", s.uiSounds) { v -> vm.set { x -> x.copy(uiSounds = v) } } }
        item {
            DropRow(vm, "Sound style", "Ember wood: soft knocks with a faint crackle. Hearth glow: warm, rounded tones. Chime: airy bell tones", listOf("Ember wood (default)", "Hearth glow", "Chime"), s.uiSoundStyle.coerceIn(0, 2)) { i ->
                vm.set { x -> x.copy(uiSoundStyle = i) }
                Sounds.style = i
                Sounds.select()
            }
        }
    }
}


@Composable
private fun AppearancePage(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val names = listOf("Off white" to "Warm light background", "Dark grey" to "The default", "Black" to "True black for AMOLED screens", "Follow system" to "Switches with Android")
    val p = LocalPal.current
    val ctxIcons = androidx.compose.ui.platform.LocalContext.current
    val packs = remember { app.hearth.home.IconPacks.installed(ctxIcons) }
    Page {
        item { SectionTitle("Theme") }
        names.forEachIndexed { i, (t, s) ->
            item { SettingRow(t, s, if (d.settings.theme.ordinal == i) "Selected" else null) { vm.set { x -> x.copy(theme = ThemeMode.values()[i]) } } }
        }
        item { SectionTitle("Accent colour") }
        accentColors.chunked(5).forEachIndexed { r, row ->
            item {
                Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEachIndexed { c, color ->
                        val i = r * 5 + c
                        FocusBox({ vm.set { x -> x.copy(accent = i) } }, Modifier, CircleShape) {
                            Box(Modifier.padding(6.dp).size(44.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
                                if (d.settings.accent == i) Label("✓", size = 20, color = p.onAccent, weight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        item { SubLabel(accentNames[d.settings.accent.coerceIn(0, accentNames.size - 1)], Modifier.padding(horizontal = 14.dp, vertical = 6.dp), 15) }
        val classic = d.settings.gameStyle == 0
        // a custom background image exists only in the Classic design; Showcase draws each game's own background
        item { SectionTitle(if (classic) "Background image" else "Background") }
        if (classic) {
            item {
                SettingRow("Choose an image", if (d.settings.bgImage == null) "Using the plain theme background" else "Custom image in use") {
                    vm.pickImage?.invoke { uri -> vm.setBackground(uri) }
                }
            }
            if (d.settings.bgImage != null) item { SettingRow("Remove image") { vm.setBackground(null) } }
        }
        item { SectionTitle("Apps list") }
        if (packs.isEmpty()) {
            item { SettingRow("Icon pack", "No icon pack installed. Packs in the usual launcher format (Nova, ADW, Apex) work here", "None") { } }
        } else {
            val packNames = listOf("None (system icons)") + packs.map { it.label }
            val cur = packs.indexOfFirst { it.pkg == d.settings.iconPack } + 1
            item {
                DropRow(vm, "Icon pack", "Apps the pack does not cover keep their own icon", packNames, cur) { i ->
                    vm.set { x -> x.copy(iconPack = if (i == 0) "" else packs[i - 1].pkg) }
                }
            }
        }
        item { ToggleRow("Darken light icons", "In the light theme, icons that are white outlines are drawn dark so they stay visible", d.settings.darkenIcons) { v -> vm.set { x -> x.copy(darkenIcons = v) } } }
        item {
            SettingRow("Background blur", if (classic) "Softens your custom background image" else "Softens the Showcase and game page backgrounds", if (d.settings.bgBlur == 0) "Off" else d.settings.bgBlur.toString()) {
                vm.dialog = Dlg.Slider("Background blur", 0, 30, d.settings.bgBlur, "") { v -> vm.set { x -> x.copy(bgBlur = v) } }
            }
        }
    }
}

@Composable
private fun PlatformsPage(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    Page {
        item { SectionTitle("Folders") }
        item {
            SettingRow("Main ROM folder", d.settings.romRoot.ifBlank { "Not set" }, "Choose") {
                vm.pickFolder?.invoke { path ->
                    vm.set { it.copy(romRoot = path) }
                    // platforms are added for the folders that hold games
                    vm.rescan()
                }
            }
        }
        item { SettingRow("Scan every platform again", "Finds new games and removes missing ones") { vm.rescan() } }
        item { SectionTitle("Platforms") }
        d.systems.forEach { s ->
            item {
                val emu = Catalog.all(d).find { it.id == s.emulatorId }
                SettingRow(s.name, s.folder.ifBlank { "No folder" }, emu?.name) { vm.open(Screen.SystemEdit(s.id)) }
            }
        }
        item { SettingRow("Add a platform") { vm.dialog = Dlg.AddSystem } }
        item { SectionTitle("Hidden games per platform") }
        var any = false
        d.systems.forEach { sys ->
            val n = vm.gamesOf(sys.id, true).size
            if (n > 0) {
                any = true
                item { SettingRow(sys.name, "$n hidden", "Show") { vm.open(Screen.Games(sys.id, true)) } }
            }
        }
        if (!any) item { Note("Nothing is hidden. Hide a game from its options menu (X).") }
    }
}

@Composable
private fun BackupPage(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val s = d.settings
    val files = remember(s.lastBackup) { Backup.list() }
    Page {
        item { SectionTitle("Back up") }
        item { SettingRow("Back up now", "Saved in Documents/Hearth") { vm.backupNow() } }
        item { ToggleRow("Weekly backup", "Keeps the newest ten", s.weeklyBackup) { v -> vm.set { x -> x.copy(weeklyBackup = v) } } }
        item { ToggleRow("Include API keys", "Off by default. Anyone with the file could use them", s.backupKeys) { v -> vm.set { x -> x.copy(backupKeys = v) } } }
        item { SectionTitle("Restore") }
        if (files.isEmpty()) item { SubLabel("No backups found in Documents/Hearth.", Modifier.padding(horizontal = 14.dp), 15) }
        files.forEach { f ->
            item {
                SettingRow(f.name.removePrefix("hearth-backup-").removeSuffix(".json"), null, "Restore") {
                    vm.dialog = Dlg.Confirm("Restore this backup?", "Your current platforms, favorites and settings are replaced. API keys on this device stay unless the backup has its own.", danger = true) { vm.restore(f) }
                }
            }
        }
        item { SectionTitle("From other frontends") }
        item { SubLabel("Scan your platforms first so Hearth knows your games.", Modifier.padding(horizontal = 14.dp), 14, 2) }
        item { SettingRow("ES-DE", "Pick the ES-DE folder. Favorites and covers come over") { vm.pickFolder?.invoke { vm.importFrom("esde", it) } } }
        item { SettingRow("Pegasus", "Pick the folder with metadata.pegasus.txt. Launch commands come over") { vm.pickFolder?.invoke { vm.importFrom("pegasus", it) } } }
        item { SettingRow("Folder of images", "Pictures named like the games become covers") { vm.pickFolder?.invoke { vm.importFrom("media", it) } } }
    }
}

@Composable
private fun ArtworkPage(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val s = d.settings
    val names = app.hearth.home.Scrapers.all.map { it.name }
    val ready = vm.detailSources().size
    Page {
        item { SectionTitle("Accounts and keys") }
        keyRows(vm, s).forEach { r -> item { SettingRow(r.title, r.sub, r.state) { r.edit() } } }
        item { Note("Used for both artwork and details. Libretro needs no key. Keys stay on this device and are left out of backups unless you allow it.") }
        item { SectionTitle("Artwork") }
        item { DropRow(vm, "Preferred source", "Tried first for covers", names, s.scraper.coerceIn(0, names.size - 1)) { i -> vm.set { x -> x.copy(scraper = i) } } }
        item { ToggleRow("Try the other sources too", "If the preferred one finds nothing or fails, the next one is tried, and so on", s.scraperFallback) { v -> vm.set { x -> x.copy(scraperFallback = v) } } }
        item { ToggleRow("Pick covers automatically", "Fill in missing covers without asking", s.autoCover) { v -> vm.set { x -> x.copy(autoCover = v) } } }
        item { SettingRow("Fetch artwork for all platforms", "Finds the covers and wide pictures that are missing") { vm.fetchAllArtwork() } }
        item { Note("Box art shape and \"Find missing covers\" are in each platform's settings.") }
        item { SectionTitle("Metadata") }
        item { Note("Details come from TheGamesDB first, then IGDB, then ScreenScraper. Only sources with a key are used.") }
        item { ToggleRow("Fetch details for new games", "Release date, genre, developer, publisher and a short description", s.autoDetails) { v -> vm.set { x -> x.copy(autoDetails = v) } } }
        item { SettingRow("Fetch game details", "$ready of 3 sources ready", "Start") { vm.fetchAllDetails() } }
        item { SectionTitle("Maintenance") }
        item { SettingRow("Replace Artwork & Metadata", "Fetch it again for the platforms you choose") { vm.dialog = Dlg.ReplaceOptions } }
    }
}

internal class KeyRow(val title: String, val sub: String, val state: String, val edit: () -> Unit)

/** The key and account fields of every scraper that needs one. Used by Settings and by the first-run setup. */
internal fun keyRows(vm: AppViewModel, s: app.hearth.home.Settings): List<KeyRow> {
    fun row(title: String, sub: String, value: String, secret: Boolean = true, save: (app.hearth.home.Settings, String) -> app.hearth.home.Settings) =
        KeyRow(title, sub, if (value.isBlank()) "Not set" else "Set") {
            vm.dialog = Dlg.Text(title, value, secret) { v -> vm.set { x -> save(x, v.trim()) } }
        }
    return listOf(
        KeyRow("SteamGridDB key", "Free from steamgriddb.com. Saving it fetches missing artwork", if (s.steamGridKey.isBlank()) "Not set" else "Set") {
            vm.dialog = Dlg.Text("SteamGridDB key", s.steamGridKey, true) { v -> vm.saveSteamGridKey(v) }
        },
        row("TheGamesDB key", "Free from thegamesdb.net. Also used for game details", s.gamesDbKey) { x, v -> x.copy(gamesDbKey = v) },
        row("IGDB client id", "Free Twitch developer application, dev.twitch.tv", s.igdbId, false) { x, v -> x.copy(igdbId = v) },
        row("IGDB client secret", "From the same Twitch application", s.igdbSecret) { x, v -> x.copy(igdbSecret = v) },
        row("ScreenScraper developer id", "ScreenScraper asks apps for developer credentials, see screenscraper.fr", s.ssDevId, false) { x, v -> x.copy(ssDevId = v) },
        row("ScreenScraper developer password", "Goes with the developer id", s.ssDevPass) { x, v -> x.copy(ssDevPass = v) },
        row("ScreenScraper user name", "Your free ScreenScraper account. Optional, gives more requests", s.ssUser, false) { x, v -> x.copy(ssUser = v) },
        row("ScreenScraper password", "Optional", s.ssPass) { x, v -> x.copy(ssPass = v) },
    )
}

@Composable
private fun EmulatorsPage(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    Page {
        item { ToggleRow("Choose emulator per game", "Adds an emulator option to each game's menu", d.settings.perGameEmulator) { v -> vm.set { x -> x.copy(perGameEmulator = v) } } }
        item { Note("Install emulators separately. Pick which one a platform uses in its settings, or per game from the game menu.") }
        // one heading per maker; in each group the installed emulators first, then alphabetical
        val groups = Catalog.all(d).groupBy { Catalog.emulatorGroup(it) }.toList()
            .sortedWith(compareBy({ Catalog.emulatorGroupOrder(it.first).first }, { Catalog.emulatorGroupOrder(it.first).second }))
        fun LazyListScope.emuRows(list: List<EmulatorDef>) {
            list.sortedWith(compareBy({ !vm.isInstalled(it) }, { it.name.lowercase() })).forEach { e ->
                val installed = vm.isInstalled(e)
                item(key = e.id) {
                    val how = when (e.kind) {
                        LaunchKind.DIRECT -> if (e.spec == null) "Opens the app" else "Starts the game"
                        LaunchKind.SHORTCUT -> "Shortcuts"
                        LaunchKind.LEARNED -> "Shortcuts"
                        LaunchKind.OPEN_ONLY -> "Opens the app"
                    }
                    val from = if (installed) null else (app.hearth.home.ui.emuSourceText(e.id) ?: "not on GitHub or Google Play")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SettingRow(e.name, (if (installed) "Installed  ·  " else "") + how + if (from != null) "  ·  " + from else "", if (installed) "›" else null, modifier = Modifier.weight(1f)) {
                            vm.dialog = Dlg.EmuDetail(e.id)
                        }
                        if (!installed) {
                            Spacer(Modifier.width(8.dp))
                            EmuGetAction(vm, e)
                        }
                    }
                }
            }
        }
        groups.forEach { (group, list) -> item(key = "group-$group") { SectionTitle(group) }; emuRows(list) }
        item { SectionTitle("More") }
        item {
            SettingRow("Add your own emulator", "Name and package, then set a launch command per platform") {
                vm.dialog = Dlg.Text("Name,package.name", "") { v ->
                    val name = v.substringBefore(',').trim()
                    val pkg = v.substringAfter(',', "").trim()
                    if (name.isBlank() || pkg.isBlank()) vm.say("Write it as Name,package.name")
                    else vm.addCustomEmulator(EmulatorDef(id = "custom-" + pkg, name = name, packages = listOf(pkg), custom = true))
                }
            }
        }
        item { SettingRow("Update emulator definitions", "Downloads them and asks before using them") { vm.fetchProfiles() } }
    }
}

@Composable
private fun ControlsPage(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val s = d.settings
    Page {
        item { SectionTitle("Buttons") }
        item {
            ChoiceRow(
                "Controller", "Auto shows the button hints and says Press A when a controller is found. Switch it on or off if Hearth guesses wrong. It changes hints and wording, not the layout",
                listOf("Auto", "On", "Off"), s.controllerMode.coerceIn(0, 2),
            ) { i -> vm.set { x -> x.copy(controllerMode = i) } }
        }
        item {
            ChoiceRow(
                "Button layout", "Which button confirms. If the wrong one does, switch this or use Learn the confirm button.",
                listOf("Standard: the button labeled A confirms", "Swapped: the button labeled B confirms"),
                if (s.nintendoLayout) 1 else 0,
            ) { i -> vm.set { x -> x.copy(nintendoLayout = i == 1) } }
        }
        item { SettingRow("Learn the confirm button", "Press the button that should confirm and Hearth sets the layout", "Start") { vm.askConfirmButton() } }
        if (BuildConfig.QAM) item { ToggleRow("Quick Access Menu", "Select opens it. On touch, swipe in from the middle of the right edge. Works inside Hearth", s.qam) { v -> vm.set { x -> x.copy(qam = v) } } }
        if (BuildConfig.QAM && s.qam) item { SettingRow("Replay the menu tour", "Five cards about the Quick Access Menu") { vm.startQamTour() } }
        item { ToggleRow("Vibration", null, s.haptics) { v -> vm.set { x -> x.copy(haptics = v) } } }
        item {
            SettingRow("Button help", "What every button does") {
                vm.dialog = Dlg.Info(
                    "Button help",
                    "D-pad or stick: move\nA: select\nB: back, or switch between the platform chooser and the game launcher\nX: game menu\nY: favorite, or search on the platform list\nL1 / R1: switch platform, or page in settings\nStart: settings",
                )
            }
        }
        item { SectionTitle("System") }
        item { SettingRow("All files access", "Needed to read your ROM folders", if (vm.hasStorageAccess()) "Allowed" else "Not allowed") { vm.requestStorageAccess() } }
        item {
            SettingRow(
                "Root access", "Optional. Adds a Switch button that lists running apps and closes them. Hearth only asks when you press this",
                if (!vm.rootAvailable) "No root found" else if (s.rootGranted) "Granted" else "Not granted",
            ) {
                if (!vm.rootAvailable) vm.say("This device has no su binary")
                else if (s.rootGranted) vm.dialog = Dlg.Confirm("Turn the Switch button off?", "The button disappears. You can grant root again here at any time.", danger = false) { vm.revokeRootButton() }
                else vm.requestRoot()
            }
        }
    }
}



@Composable
private fun AboutPage(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val s = d.settings
    val u = vm.update
    Page {
        item { SectionTitle("Updates") }
        item { SettingRow("Hearth " + BuildConfig.VERSION_NAME + " \"" + BuildConfig.UPDATE_NAME + "\"", "Updates come only from GitHub releases") { vm.checkUpdate() } }
        if (u != null && u.newer) item { SettingRow("Version " + u.version + " is available", "Downloaded and checked against its SHA-256 first", "Install") { vm.installUpdate() } }
        item { ToggleRow("Check automatically", null, s.autoUpdate) { v -> vm.set { x -> x.copy(autoUpdate = v) } } }
        item { ToggleRow("Include pre-releases", null, s.prerelease) { v -> vm.set { x -> x.copy(prerelease = v) } } }
        item {
            SettingRow("GitHub repository", "owner/name that publishes releases", Updater.repo(s)) {
                vm.dialog = Dlg.Text("GitHub repository", Updater.repo(s)) { v -> vm.set { x -> x.copy(repo = v.trim()) } }
            }
        }
        item { SectionTitle("Help") }
        item { SettingRow("Replay the tour", "The five-card introduction from the first start") { vm.startTour() } }
        item { Note("Screen scaling is experimental. If something looks wrong on your device, check \"Simulate screen\" and report the screen size shown below.") }
        item {
            val sz = LocalScreenSize.current
            val dev = vm.controllerDevice
            val ctl = when (s.controllerMode) {
                1 -> "controller set to On"
                2 -> "controller set to Off"
                else -> if (vm.controller) "controller in use" + (if (dev != null) " ($dev)" else "") else "controller not detected"
            }
            val screenInfo = sz.width.value.roundToInt().toString() + " x " + sz.height.value.roundToInt() + " units, " + (if (LocalCompact.current) "compact" else "wide") +
                " layout" + (if (upright()) ", upright" else "") + " · " + ctl + " · spec " + ScaleSpec.VERSION
            SettingRow("Screen", screenInfo) { vm.dialog = Dlg.Info("Screen", screenInfo) }
        }
        item {
            DropRow(
                vm, "Simulate screen", "Shows Hearth as it looks on another screen shape, to check the layouts. Only the layout is simulated: sizes on the glass differ from a real device",
                SimScreens.names, s.simScreen.coerceIn(0, SimScreens.names.lastIndex),
            ) { i -> vm.set { x -> x.copy(simScreen = i) } }
        }
        item { SettingRow("Copy launch log", "For bug reports. Contains game titles and emulator names") { vm.copyLog() } }
        item { SettingRow("Diagnostics", "Emulators found, folders, permissions") { vm.dialog = Dlg.Info("Diagnostics", vm.diagnostics()) } }
        item { SectionTitle("About") }
        item { Note("Hearth is a launcher. It does not include any games, firmware or keys. Bring your own files.") }
        item {
            val row = remember { androidx.compose.ui.focus.FocusRequester() }
            SettingRow("Licences", "The full licence text and notices", modifier = Modifier.focusRequester(row)) {
                LastFocus.current = row // a tap does not focus the row, and closing the pop-up must come back here
                vm.dialog = Dlg.Licences
            }
        }
    }
}
