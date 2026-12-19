package app.hearth.home.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.border
import kotlinx.coroutines.launch
import app.hearth.home.AppData
import app.hearth.home.AppViewModel
import app.hearth.home.Dlg
import app.hearth.home.GameEntry
import app.hearth.home.Root
import app.hearth.home.Screen
import app.hearth.home.ThemeMode
import kotlinx.coroutines.delay

/** Opens the Quick Access Menu, or null while it is switched off. The clock and battery use it. */
val LocalQamOpen = androidx.compose.runtime.staticCompositionLocalOf<(() -> Unit)?> { null }

/** The tabs in order. "Running apps" only exists when root was granted. */
private val qamTabs = listOf("quick" to "Quick settings", "game" to "This game", "apps" to "Running apps", "activity" to "Activity", "shortcuts" to "Shortcuts")

private object QIcons {
    val tab = mapOf(
        "quick" to listOf("M13 2 4 14h7l-1 8 9-12h-7z"),
        "game" to listOf("M3 12a5 5 0 0 1 5-5h8a5 5 0 0 1 5 5v1a4 4 0 0 1-7 2.6L13 15h-2l-1 .6A4 4 0 0 1 3 13zM6.5 11h3M8 9.5v3M15.5 10.5h.01M17.5 12.5h.01"),
        "apps" to listOf("M4 8h16v12H4zM7 5h10"),
        "activity" to listOf("M6 9a6 6 0 0 1 12 0c0 6 2.5 7.5 2.5 7.5h-17S6 15 6 9M10 20a2 2 0 0 0 4 0"),
        "shortcuts" to listOf("M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z"),
    )
    val sun = listOf("M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0", "M12 3v2M12 19v2M3 12h2M19 12h2M5.6 5.6l1.4 1.4M17 17l1.4 1.4M5.6 18.4L7 17M17 7l1.4-1.4")
    val volume = listOf("M4 9.5h3.5L12 6v12l-4.5-3.5H4z", "M15.5 9a4 4 0 0 1 0 6", "M18 6.5a8 8 0 0 1 0 11")
    val wifi = listOf("M2 9a15 15 0 0 1 20 0", "M5 12.5a10 10 0 0 1 14 0", "M8.5 16a5 5 0 0 1 7 0", "M12 19.5h.01")
    val bluetooth = listOf("M7 7l10 10-5 5V2l5 5L7 17")
    val moon = listOf("M20 14.5A8 8 0 0 1 9.5 4a8 8 0 1 0 10.5 10.5z")
    val lock = listOf("M5 11h14v9H5z", "M8 11V8a4 4 0 0 1 8 0v3")
    val theme = listOf("M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0 -18", "M12 3v18")
    val eye = listOf("M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12z", "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0")
}

private fun startIntent(ctx: Context, i: Intent) { runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }

/**
 * The Quick Access Menu: a side panel with an icon rail in landscape, a bottom sheet in portrait. It lives inside Hearth only.
 * Two levels: the tab rail, and the list of the open tab. A moves from the rail into the list, B moves back to the rail,
 * and B on the rail closes the menu. A slider must be picked with A, changed with left and right, and confirmed with A (B cancels).
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun QamPanel(vm: AppViewModel) {
    if (!vm.qam) return
    val d by vm.data.collectAsState()
    val p = LocalPal.current
    val compact = LocalCompact.current
    val root = d.settings.rootGranted
    val tabs = qamTabs.filter { it.first != "apps" || root }
    val tab = if (tabs.any { it.first == vm.qamTab }) vm.qamTab else "quick"
    val fr = remember { FocusRequester() }
    var hasFocus by remember { mutableStateOf(false) }
    var railFocused by remember { mutableStateOf(false) }
    val reqs = remember { qamTabs.associate { it.first to FocusRequester() } }
    // like a dialog: pull the controller into the panel, and keep it there
    LaunchedEffect(Unit) {
        for (w in longArrayOf(120, 250, 500)) {
            delay(w)
            if (!hasFocus && vm.dialog == null) runCatching { fr.requestFocus() }
        }
    }
    LaunchedEffect(tab) { if (tab == "apps") vm.loadRunning() }
    // B: first back to the tab rail, then close
    DisposableEffect(tab) {
        vm.qamToRail = { if (!railFocused) { runCatching { reqs[tab]?.requestFocus() }; true } else false }
        onDispose { vm.qamToRail = null; vm.qamCancel = null }
    }
    val close = { vm.qam = false }
    val from = when (val c = vm.current) {
        is Screen.Platforms -> "Systems"
        is Screen.Games -> d.systems.find { it.id == c.systemId }?.name ?: "Games"
        is Screen.Game -> "Game page"
        is Screen.Settings -> "Settings"
        else -> "Hearth"
    }
    val title = tabs.firstOrNull { it.first == tab }?.second ?: "Quick settings"
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close() },
    ) {
        val shape = if (compact) RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp) else RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp)
        val place = if (compact) Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.78f)
        else Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(410.dp)
        val hints = when {
            vm.qamCancel != null -> listOf("◀▶" to "Change", "A" to "Confirm", "B" to "Cancel")
            railFocused -> listOf("A" to "Open", "B" to "Close")
            else -> listOf("A" to "Select", "B" to "Back")
        }
        Column(
            place.clip(shape).background(p.surface)
                .pointerInput(Unit) { detectTapGestures { } }
                .focusProperties { exit = { FocusRequester.Cancel } }
                .focusRequester(fr)
                .onFocusChanged { hasFocus = it.hasFocus }
                .focusGroup(),
        ) {
            if (compact) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp).onFocusChanged { railFocused = it.hasFocus }.focusGroup(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    tabs.forEach { (id, name) -> RailButton(vm, id, name, id == tab, reqs[id]!!) }
                }
                QamHeader(title, from, Modifier.padding(horizontal = 18.dp))
                QamContent(vm, d, tab, Modifier.weight(1f), close)
            } else {
                Row(Modifier.fillMaxSize()) {
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 16.dp), horizontalArrangement = Arrangement.End) { StatusBar() }
                        QamHeader(title, from, Modifier.padding(horizontal = 18.dp, vertical = 8.dp))
                        QamContent(vm, d, tab, Modifier.weight(1f), close)
                        HintBar(hints)
                    }
                    Column(
                        Modifier.width(64.dp).fillMaxHeight().padding(top = 16.dp).onFocusChanged { railFocused = it.hasFocus }.focusGroup(),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        tabs.forEach { (id, name) -> RailButton(vm, id, name, id == tab, reqs[id]!!) }
                    }
                }
            }
        }
    }
}

@Composable
private fun QamHeader(title: String, from: String, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Label(title, size = 22, weight = FontWeight.SemiBold)
        SubLabel("Opened from $from", size = 13, maxLines = 1)
    }
}

@Composable
private fun RailButton(vm: AppViewModel, id: String, name: String, active: Boolean, req: FocusRequester) {
    val p = LocalPal.current
    val fm = LocalFocusManager.current
    val compact = LocalCompact.current
    FocusBox(
        { fm.moveFocus(if (compact) FocusDirection.Down else FocusDirection.Left) },
        Modifier.size(44.dp).focusRequester(req), CircleShape,
        background = if (active) p.accent else Color.Transparent, onFocus = { vm.qamTab = id }, elevate = false,
    ) {
        SvgIcon(QIcons.tab[id] ?: Icons.settings, Modifier.align(Alignment.Center), 22.dp, if (active) p.onAccent else p.sub)
    }
}

@Composable
private fun QamContent(vm: AppViewModel, d: AppData, tab: String, modifier: Modifier, close: () -> Unit) {
    val ctx = LocalContext.current
    LazyColumn(modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (tab) {
            "quick" -> quickTab(vm, d, ctx)
            "game" -> gameTab(vm, d, close)
            "apps" -> appsTab(vm, close)
            "activity" -> activityTab(vm, d)
            else -> shortcutsTab(vm, d, ctx, close)
        }
    }
}

// ---------- quick settings ----------

private fun LazyListScope.quickTab(vm: AppViewModel, d: AppData, ctx: Context) {
    val root = d.settings.rootGranted
    item { BrightnessRow(vm, ctx) }
    item { VolumeRow(vm, ctx) }
    item {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WifiTile(vm, root, Modifier.weight(1f))
            BluetoothTile(vm, root, Modifier.weight(1f))
            DndTile(ctx, Modifier.weight(1f))
        }
    }
    item {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RotationTile(ctx, Modifier.weight(1f))
            val modes = listOf("Off white", "Dark grey", "Black", "Follow system")
            Tile("Theme", modes.getOrElse(d.settings.theme.ordinal) { "" }, false, QIcons.theme, Modifier.weight(1f)) {
                vm.set { x -> x.copy(theme = ThemeMode.values()[(x.theme.ordinal + 1) % ThemeMode.values().size]) }
            }
            Tile("Keep awake", if (d.settings.keepAwake) "On" else "Off", d.settings.keepAwake, QIcons.eye, Modifier.weight(1f)) {
                vm.set { x -> x.copy(keepAwake = !x.keepAwake) }
            }
        }
    }
    item {
        val p = LocalPal.current
        val bat = remember {
            val i = ctx.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = i?.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = i?.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100) ?: 100
            val st = i?.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = st == android.os.BatteryManager.BATTERY_STATUS_CHARGING || st == android.os.BatteryManager.BATTERY_STATUS_FULL
            (if (level >= 0) (level * 100 / scale).toString() + "%" else "") to charging
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.btn).padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SvgIcon(Icons.battery, size = 20.dp)
            Label(bat.first, size = 18, weight = FontWeight.SemiBold)
            Label(if (bat.second) "Charging" else "On battery", Modifier.weight(1f), 13, p.sub)
        }
    }
}

@Composable
private fun Tile(title: String, sub: String, on: Boolean, icon: List<String>, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalPal.current
    val fg = if (on) p.onAccent else p.text
    FocusBox(onClick, modifier.heightIn(min = 72.dp), RoundedCornerShape(14.dp), background = if (on) p.accent else p.btn) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SvgIcon(icon, size = 20.dp, color = fg)
            Label(title, size = 13, color = fg, weight = FontWeight.SemiBold)
            Label(sub, size = 12, color = fg.copy(alpha = 0.78f))
        }
    }
}

/**
 * A card with a bar. It has to be picked first: A starts changing it, left and right change the value in steps of 5,
 * A confirms and B cancels (the old value comes back). Until then left and right move on to the tab rail as everywhere else.
 * On touch a tap or a drag on the bar sets the value at once.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun SliderRow(vm: AppViewModel, title: String, icon: List<String>, value: Int, onChange: (Int) -> Unit) {
    val p = LocalPal.current
    val change by rememberUpdatedState(onChange)
    val now by rememberUpdatedState(value)
    var editing by remember { mutableStateOf(false) }
    var start by remember { mutableIntStateOf(value) }
    fun stop() { editing = false; vm.qamCancel = null }
    DisposableEffect(Unit) { onDispose { if (editing) vm.qamCancel = null } }
    Box(
        Modifier
            .onFocusChanged { if (!it.hasFocus && editing) stop() }
            .onPreviewKeyEvent { e ->
                if (!editing) false
                else if (e.key == Key.DirectionLeft || e.key == Key.DirectionRight) {
                    if (e.type == KeyEventType.KeyDown) change((now + if (e.key == Key.DirectionRight) 5 else -5).coerceIn(0, 100))
                    true
                } else e.key == Key.DirectionUp || e.key == Key.DirectionDown
            },
    ) {
        FocusBox(
            {
                if (editing) stop()
                else { start = now; editing = true; vm.qamCancel = { change(start); stop() } }
            },
            Modifier.fillMaxWidth().heightIn(min = 60.dp), RoundedCornerShape(14.dp), background = p.btn,
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SvgIcon(icon, size = 22.dp, color = if (editing) p.accent else p.text)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Label(title, size = 14, weight = FontWeight.Medium)
                        Label(if (editing) "$value%  ·  A to confirm" else "$value%", size = 13, color = if (editing) p.accent else p.sub)
                    }
                    Row(
                        Modifier.fillMaxWidth().height(22.dp)
                            .pointerInput(Unit) { detectTapGestures { o -> change((o.x / size.width * 100).toInt().coerceIn(0, 100)) } }
                            .pointerInput(Unit) { detectHorizontalDragGestures { c, _ -> change((c.position.x / size.width * 100).toInt().coerceIn(0, 100)) } },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val r = if (editing) 10.dp else 8.dp
                        Box(Modifier.weight(value.coerceAtLeast(1) / 100f).height(6.dp).clip(RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp)).background(p.accent))
                        Box(Modifier.size(r * 2).clip(CircleShape).background(p.btn).border(2.dp, p.accent, CircleShape))
                        Box(Modifier.weight((100 - value).coerceAtLeast(1) / 100f).height(6.dp).clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp)).background(p.surface2))
                    }
                }
            }
        }
    }
}

@Composable
private fun BrightnessRow(vm: AppViewModel, ctx: Context) {
    var allowed by remember { mutableStateOf(android.provider.Settings.System.canWrite(ctx)) }
    var pct by remember { mutableIntStateOf(runCatching { android.provider.Settings.System.getInt(ctx.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS, 128) * 100 / 255 }.getOrDefault(50)) }
    LaunchedEffect(Unit) { while (true) { allowed = android.provider.Settings.System.canWrite(ctx); delay(1000) } }
    if (allowed) {
        SliderRow(vm, "Brightness", QIcons.sun, pct) { v ->
            pct = v
            runCatching {
                android.provider.Settings.System.putInt(ctx.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE, android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
                android.provider.Settings.System.putInt(ctx.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS, (v * 255 / 100).coerceIn(1, 255))
            }
        }
    } else {
        SettingRow("Brightness", "Needs the Modify system settings permission", "Allow", icon = QIcons.sun) { openWriteSettings(ctx) }
    }
}

private fun openWriteSettings(ctx: Context) =
    startIntent(ctx, Intent(android.provider.Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + ctx.packageName)))

@Composable
private fun VolumeRow(vm: AppViewModel, ctx: Context) {
    val am = remember { ctx.getSystemService(android.media.AudioManager::class.java) }
    val stream = android.media.AudioManager.STREAM_MUSIC
    val max = remember { am.getStreamMaxVolume(stream).coerceAtLeast(1) }
    var pct by remember { mutableIntStateOf(am.getStreamVolume(stream) * 100 / max) }
    var lastSet by remember { mutableStateOf(0L) }
    val scope = rememberCoroutineScope()
    // follow the volume keys too, but never fight the slider while it is being moved
    LaunchedEffect(Unit) {
        while (true) {
            delay(700)
            if (System.currentTimeMillis() - lastSet > 1500) pct = am.getStreamVolume(stream) * 100 / max
        }
    }
    SliderRow(vm, "Volume", QIcons.volume, pct) { v ->
        pct = v
        lastSet = System.currentTimeMillis()
        val target = (v * max + 50) / 100
        runCatching { am.setStreamVolume(stream, target, 0) }
        // some devices ignore the call: with root, set it through the media session instead
        if (runCatching { am.getStreamVolume(stream) }.getOrDefault(target) != target && vm.data.value.settings.rootGranted) {
            scope.launch(kotlinx.coroutines.Dispatchers.IO) { Root.setVolume(target) }
        }
    }
}

@Composable
private fun WifiTile(vm: AppViewModel, root: Boolean, modifier: Modifier) {
    val ctx = LocalContext.current
    val wm = remember { ctx.applicationContext.getSystemService(android.net.wifi.WifiManager::class.java) }
    var on by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { while (true) { on = runCatching { wm.isWifiEnabled }.getOrDefault(false); delay(1000) } }
    Tile("Wi-Fi", if (on) "On" else "Off", on, QIcons.wifi, modifier) {
        if (root) { on = !on; vm.rootToggle("wifi", on) } else startIntent(ctx, Intent(android.provider.Settings.Panel.ACTION_WIFI))
    }
}

@Composable
private fun BluetoothTile(vm: AppViewModel, root: Boolean, modifier: Modifier) {
    val ctx = LocalContext.current
    val bt = remember { ctx.getSystemService(android.bluetooth.BluetoothManager::class.java)?.adapter }
    var on by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { while (true) { on = runCatching { bt?.isEnabled == true }.getOrDefault(false); delay(1000) } }
    Tile("Bluetooth", if (on) "On" else "Off", on, QIcons.bluetooth, modifier) {
        if (root) { on = !on; vm.rootToggle("bt", on) } else startIntent(ctx, Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))
    }
}

@Composable
private fun DndTile(ctx: Context, modifier: Modifier) {
    val nm = remember { ctx.getSystemService(android.app.NotificationManager::class.java) }
    var on by remember { mutableStateOf(nm.currentInterruptionFilter != android.app.NotificationManager.INTERRUPTION_FILTER_ALL) }
    val granted = nm.isNotificationPolicyAccessGranted
    Tile("Do not disturb", if (!granted) "Allow first" else if (on) "On" else "Off", on && granted, QIcons.moon, modifier) {
        if (granted) {
            on = !on
            runCatching { nm.setInterruptionFilter(if (on) android.app.NotificationManager.INTERRUPTION_FILTER_PRIORITY else android.app.NotificationManager.INTERRUPTION_FILTER_ALL) }
        } else startIntent(ctx, Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
    }
}

@Composable
private fun RotationTile(ctx: Context, modifier: Modifier) {
    var allowed by remember { mutableStateOf(android.provider.Settings.System.canWrite(ctx)) }
    var auto by remember { mutableStateOf(runCatching { android.provider.Settings.System.getInt(ctx.contentResolver, android.provider.Settings.System.ACCELEROMETER_ROTATION, 1) == 1 }.getOrDefault(true)) }
    LaunchedEffect(Unit) { while (true) { allowed = android.provider.Settings.System.canWrite(ctx); delay(1000) } }
    Tile("Rotation lock", if (!allowed) "Allow first" else if (!auto) "On" else "Off", allowed && !auto, QIcons.lock, modifier) {
        if (allowed) {
            auto = !auto
            runCatching { android.provider.Settings.System.putInt(ctx.contentResolver, android.provider.Settings.System.ACCELEROMETER_ROTATION, if (auto) 1 else 0) }
        } else openWriteSettings(ctx)
    }
}

// ---------- this game ----------

private fun LazyListScope.gameTab(vm: AppViewModel, d: AppData, close: () -> Unit) {
    val cur = vm.current
    val g: GameEntry? = when (cur) {
        is Screen.Game -> d.games.values.flatten().find { it.id == cur.gameId }
        is Screen.Games -> vm.focusMemory[cur.systemId]?.let { id -> d.games[cur.systemId].orEmpty().find { it.id == id } }
        else -> null
    }
    if (g != null) {
        val m = d.meta[g.id]
        val isApp = g.systemId == "android"
        item { Label(m?.titleOverride ?: g.title, Modifier.padding(horizontal = 6.dp, vertical = 4.dp), 18, weight = FontWeight.SemiBold) }
        item { SettingRow("Play") { close(); vm.play(g) } }
        item { SettingRow(if (m?.favorite == true) "Remove from favorites" else "Add to favorites") { vm.toggleFavorite(g) } }
        item {
            SettingRow("Resync artwork", "Fetch cover, background art or details again") {
                vm.dialog = Dlg.Pick("Resync " + g.title, listOf("Covers only", "Details only", "Covers and details"), -1) { i -> vm.resyncGame(g, if (i == 0) 0 else if (i == 1) 1 else 2) }
            }
        }
        if (!isApp) {
            if (d.settings.perGameEmulator) item { SettingRow("Emulator", if (m?.emulatorId == null) "Platform default" else null, vm.emulatorFor(g)?.name) { vm.dialog = Dlg.Emulator(g.systemId, g.id) } }
            item { SettingRow("Launch method", "Now: " + vm.methodOf(g).label) { vm.dialog = Dlg.LaunchMethod(g, g.systemId) } }
        }
        if (isApp) item { SettingRow("Remove from Android", "The app stays installed") { vm.removeAndroidApp(g) } }
        else item { SettingRow(if (m?.hidden == true) "Show again" else "Hide this game") { vm.setHidden(g, m?.hidden != true) } }
        item { SettingRow("Platform settings") { close(); vm.open(Screen.SystemEdit(g.systemId)) } }
    } else if (cur is Screen.Platforms) {
        item { Label("Platforms", Modifier.padding(horizontal = 6.dp, vertical = 4.dp), 18, weight = FontWeight.SemiBold) }
        item { SettingRow("Rescan", "Scan every platform again") { close(); vm.rescan() } }
        item { SettingRow("Reorder", "Move platforms up and down") { close(); vm.reorderMode = true } }
        item { SettingRow("Add platform") { vm.dialog = Dlg.AddSystem } }
    } else if (cur is Screen.Games && d.systems.any { it.id == cur.systemId }) {
        item { Label(d.systems.first { it.id == cur.systemId }.name, Modifier.padding(horizontal = 6.dp, vertical = 4.dp), 18, weight = FontWeight.SemiBold) }
        if (cur.systemId == "android") item { SettingRow("Add apps") { vm.dialog = Dlg.AddApps } }
        if (cur.systemId == "pc") item { SettingRow("Add game") { vm.dialog = Dlg.AddPcGame } }
        item { SettingRow("Platform settings") { close(); vm.open(Screen.SystemEdit(cur.systemId)) } }
    } else {
        item { SubLabel("Open a platform or a game to see its options here.", Modifier.padding(10.dp), 15, 3) }
    }
}

// ---------- running apps ----------

private fun LazyListScope.appsTab(vm: AppViewModel, close: () -> Unit) {
    when (vm.runningState) {
        1 -> item { SubLabel("Looking for running apps", Modifier.padding(10.dp), 15, 2) }
        3 -> item { SubLabel("Root did not answer. Check Magisk and try again.", Modifier.padding(10.dp), 15, 3) }
        else -> {
            if (vm.running.isEmpty()) item { SubLabel("No other apps are running.", Modifier.padding(10.dp), 15, 2) }
            vm.running.forEach { a ->
                item(key = a.pkg) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SettingRow(a.label, a.memory + "  ·  " + a.ago, null, Modifier.weight(1f)) { close(); vm.openApp(a.pkg) }
                        CButton("Close", { vm.closeRunning(a) })
                    }
                }
            }
            if (vm.running.isNotEmpty()) item { SettingRow("Close all", "Hearth and system apps are not touched") { vm.confirmCloseAll() } }
            item { SettingRow("Refresh") { vm.loadRunning() } }
        }
    }
}

// ---------- activity ----------

private fun LazyListScope.activityTab(vm: AppViewModel, d: AppData) {
    item { SettingRow("Now", vm.busy ?: "Nothing is running") { } }
    if (vm.stoppable) item { SettingRow("Stop", "Stops the artwork search") { vm.stopFetch() } }
    item { SettingRow("Copy launch log", "For when a game does not start") { vm.copyLog() } }
    if (d.log.isNotEmpty()) item { SectionTitle("Recent launches") }
    d.log.takeLast(8).reversed().forEach { e ->
        item { SettingRow(e.game, e.emulator + if (e.method.isNotBlank()) "  ·  " + e.method else "", if (e.ok) "OK" else "Failed") { } }
    }
}

// ---------- shortcuts ----------

private fun LazyListScope.shortcutsTab(vm: AppViewModel, d: AppData, ctx: Context, close: () -> Unit) {
    item { SettingRow("Hearth settings") { close(); vm.open(Screen.Settings) } }
    item { SettingRow("Rescan all platforms") { close(); vm.rescan() } }
    item { SettingRow("Android settings") { startIntent(ctx, Intent(android.provider.Settings.ACTION_SETTINGS)) } }
    item { SettingRow("Default home app", "Make Hearth the home screen") { vm.openHomeSettings() } }
    if (d.settings.rootGranted) {
        item { SectionTitle("Power (root)") }
        item { SettingRow("Reboot") { vm.dialog = Dlg.Confirm("Reboot the device?", "Apps you have open will close.", true) { vm.rootPower(true) } } }
        item { SettingRow("Power off") { vm.dialog = Dlg.Confirm("Power off the device?", "Apps you have open will close.", true) { vm.rootPower(false) } } }
    }
}
