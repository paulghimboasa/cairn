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
import app.hearth.home.AppData
import app.hearth.home.AppViewModel
import app.hearth.home.Dlg
import app.hearth.home.GameEntry
import app.hearth.home.Screen
import app.hearth.home.ThemeMode
import kotlinx.coroutines.delay

/** Opens the Quick Access Menu, or null while it is switched off. The clock and battery use it. */
val LocalQamOpen = androidx.compose.runtime.staticCompositionLocalOf<(() -> Unit)?> { null }

/** The tabs in order. "Running apps" only exists when root was granted. */
private val qamTabs = listOf("quick" to "Quick settings", "game" to "This game", "apps" to "Running apps", "activity" to "Activity", "shortcuts" to "Shortcuts")

private fun startIntent(ctx: Context, i: Intent) { runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }

/**
 * The Quick Access Menu: a side panel in landscape, a bottom sheet in portrait. It lives inside Hearth only.
 * Select opens and closes it, B closes it. On touch, the clock and battery open it, or a swipe in from the right edge.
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
    // like a dialog: pull the controller into the panel, and keep it there
    LaunchedEffect(Unit) {
        for (w in longArrayOf(120, 250, 500)) {
            delay(w)
            if (!hasFocus && vm.dialog == null) runCatching { fr.requestFocus() }
        }
    }
    LaunchedEffect(tab) { if (tab == "apps") vm.loadRunning() }
    val close = { vm.qam = false }
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close() },
    ) {
        val shape = if (compact) RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp) else RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp)
        val place = if (compact) Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.78f)
        else Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(500.dp)
        Column(
            place.clip(shape).background(p.surface)
                .pointerInput(Unit) { detectTapGestures { } }
                .focusProperties { exit = { FocusRequester.Cancel } }
                .focusRequester(fr)
                .onFocusChanged { hasFocus = it.hasFocus }
                .focusGroup(),
        ) {
            if (compact) {
                Segmented(tabs.map { it.second }, tabs.indexOfFirst { it.first == tab }.coerceAtLeast(0), { i -> vm.qamTab = tabs[i].first }, Modifier.padding(12.dp))
                QamContent(vm, d, tab, Modifier.weight(1f), close)
            } else {
                Row(Modifier.fillMaxSize()) {
                    Column(Modifier.width(176.dp).fillMaxHeight().padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Label("Quick Access", Modifier.padding(start = 10.dp, top = 12.dp, bottom = 8.dp), 13, p.sub, FontWeight.SemiBold)
                        tabs.forEach { (id, name) ->
                            SettingRow(name, null, if (id == tab) "●" else null, onFocus = { vm.qamTab = id }) { vm.qamTab = id }
                        }
                    }
                    QamContent(vm, d, tab, Modifier.weight(1f).fillMaxHeight(), close)
                }
            }
        }
    }
}

@Composable
private fun QamContent(vm: AppViewModel, d: AppData, tab: String, modifier: Modifier, close: () -> Unit) {
    val ctx = LocalContext.current
    Column(modifier) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            when (tab) {
                "quick" -> quickTab(vm, d, ctx)
                "game" -> gameTab(vm, d, close)
                "apps" -> appsTab(vm, close)
                "activity" -> activityTab(vm, d)
                else -> shortcutsTab(vm, d, ctx, close)
            }
        }
        SubLabel("Select or B closes", Modifier.padding(start = 20.dp, bottom = 10.dp), 12, 1)
    }
}

// ---------- quick settings ----------

private fun LazyListScope.quickTab(vm: AppViewModel, d: AppData, ctx: Context) {
    val root = d.settings.rootGranted
    item { BrightnessRow(ctx) }
    item { VolumeRow(ctx) }
    item { WifiRow(vm, root) }
    item { BluetoothRow(vm, root) }
    item { DndRow(ctx) }
    item { RotationRow(ctx) }
    item {
        val modes = listOf("Off white", "Dark grey", "Black", "Follow system")
        SettingRow("Theme", null, modes.getOrElse(d.settings.theme.ordinal) { "" }) {
            vm.set { x -> x.copy(theme = ThemeMode.values()[(x.theme.ordinal + 1) % ThemeMode.values().size]) }
        }
    }
    item { ToggleRow("Keep screen on", "While Hearth is open", d.settings.keepAwake) { v -> vm.set { x -> x.copy(keepAwake = v) } } }
    item {
        val bat = remember {
            val i = ctx.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = i?.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = i?.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100) ?: 100
            val st = i?.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = st == android.os.BatteryManager.BATTERY_STATUS_CHARGING || st == android.os.BatteryManager.BATTERY_STATUS_FULL
            (if (level >= 0) (level * 100 / scale).toString() + "%" else "") to charging
        }
        SettingRow("Battery", if (bat.second) "Charging" else "On battery", bat.first) { }
    }
}

/** A row with a bar. Left and right change the value (controller), a tap or a drag on the bar does the same on touch. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun SliderRow(title: String, value: Int, onChange: (Int) -> Unit) {
    val p = LocalPal.current
    val change by rememberUpdatedState(onChange)
    Box(
        Modifier.onPreviewKeyEvent { e ->
            if (e.type == KeyEventType.KeyDown && (e.key == Key.DirectionLeft || e.key == Key.DirectionRight)) {
                change((value + if (e.key == Key.DirectionRight) 5 else -5).coerceIn(0, 100))
                true
            } else false
        },
    ) {
        FocusBox({ }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Label(title, size = 16)
                    Label("$value%", size = 14, color = p.accent, weight = FontWeight.SemiBold)
                }
                Box(
                    Modifier.fillMaxWidth().height(22.dp)
                        .pointerInput(Unit) { detectTapGestures { o -> change((o.x / size.width * 100).toInt().coerceIn(0, 100)) } }
                        .pointerInput(Unit) { detectHorizontalDragGestures { c, _ -> change((c.position.x / size.width * 100).toInt().coerceIn(0, 100)) } },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(p.surface2)) {
                        Box(Modifier.fillMaxWidth(value / 100f).fillMaxHeight().background(p.accent))
                    }
                }
            }
        }
    }
}

@Composable
private fun BrightnessRow(ctx: Context) {
    var allowed by remember { mutableStateOf(android.provider.Settings.System.canWrite(ctx)) }
    var pct by remember { mutableIntStateOf(runCatching { android.provider.Settings.System.getInt(ctx.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS, 128) * 100 / 255 }.getOrDefault(50)) }
    LaunchedEffect(Unit) { while (true) { allowed = android.provider.Settings.System.canWrite(ctx); delay(1000) } }
    if (allowed) {
        SliderRow("Brightness", pct) { v ->
            pct = v
            runCatching {
                android.provider.Settings.System.putInt(ctx.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE, android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
                android.provider.Settings.System.putInt(ctx.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS, (v * 255 / 100).coerceIn(1, 255))
            }
        }
    } else {
        SettingRow("Brightness", "Needs the Modify system settings permission", "Allow") { openWriteSettings(ctx) }
    }
}

private fun openWriteSettings(ctx: Context) =
    startIntent(ctx, Intent(android.provider.Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + ctx.packageName)))

@Composable
private fun VolumeRow(ctx: Context) {
    val am = remember { ctx.getSystemService(android.media.AudioManager::class.java) }
    val max = remember { am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var pct by remember { mutableIntStateOf(am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC) * 100 / max) }
    SliderRow("Volume", pct) { v ->
        pct = v
        runCatching { am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, (v * max + 50) / 100, 0) }
    }
}

@Composable
private fun WifiRow(vm: AppViewModel, root: Boolean) {
    val ctx = LocalContext.current
    val wm = remember { ctx.applicationContext.getSystemService(android.net.wifi.WifiManager::class.java) }
    var on by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { while (true) { on = runCatching { wm.isWifiEnabled }.getOrDefault(false); delay(1000) } }
    if (root) ToggleRow("Wi-Fi", if (on) "On" else "Off", on) { v -> on = v; vm.rootToggle("wifi", v) }
    else SettingRow("Wi-Fi", "Opens Android's Wi-Fi panel", if (on) "On" else "Off") { startIntent(ctx, Intent(android.provider.Settings.Panel.ACTION_WIFI)) }
}

@Composable
private fun BluetoothRow(vm: AppViewModel, root: Boolean) {
    val ctx = LocalContext.current
    val bt = remember { ctx.getSystemService(android.bluetooth.BluetoothManager::class.java)?.adapter }
    var on by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { while (true) { on = runCatching { bt?.isEnabled == true }.getOrDefault(false); delay(1000) } }
    if (root) ToggleRow("Bluetooth", if (on) "On" else "Off", on) { v -> on = v; vm.rootToggle("bt", v) }
    else SettingRow("Bluetooth", "Opens Android's Bluetooth settings", if (on) "On" else "Off") { startIntent(ctx, Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)) }
}

@Composable
private fun DndRow(ctx: Context) {
    val nm = remember { ctx.getSystemService(android.app.NotificationManager::class.java) }
    var on by remember { mutableStateOf(nm.currentInterruptionFilter != android.app.NotificationManager.INTERRUPTION_FILTER_ALL) }
    if (nm.isNotificationPolicyAccessGranted) {
        ToggleRow("Do not disturb", null, on) { v ->
            on = v
            runCatching { nm.setInterruptionFilter(if (v) android.app.NotificationManager.INTERRUPTION_FILTER_PRIORITY else android.app.NotificationManager.INTERRUPTION_FILTER_ALL) }
        }
    } else {
        SettingRow("Do not disturb", "Android asks once to allow this", if (on) "On" else "Off") { startIntent(ctx, Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }
    }
}

@Composable
private fun RotationRow(ctx: Context) {
    var allowed by remember { mutableStateOf(android.provider.Settings.System.canWrite(ctx)) }
    var auto by remember { mutableStateOf(runCatching { android.provider.Settings.System.getInt(ctx.contentResolver, android.provider.Settings.System.ACCELEROMETER_ROTATION, 1) == 1 }.getOrDefault(true)) }
    LaunchedEffect(Unit) { while (true) { allowed = android.provider.Settings.System.canWrite(ctx); delay(1000) } }
    if (allowed) {
        ToggleRow("Auto-rotate", "Turn off to lock the rotation", auto) { v ->
            auto = v
            runCatching { android.provider.Settings.System.putInt(ctx.contentResolver, android.provider.Settings.System.ACCELEROMETER_ROTATION, if (v) 1 else 0) }
        }
    } else {
        SettingRow("Auto-rotate", "Needs the Modify system settings permission", "Allow") { openWriteSettings(ctx) }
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
