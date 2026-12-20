package app.hearth.home.ui

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import app.hearth.home.Dlg
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.clickable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.hearth.home.AppViewModel
import app.hearth.home.Catalog
import app.hearth.home.Screen
import app.hearth.home.SystemCfg
import kotlinx.coroutines.delay
import java.util.Date

/** Simple line icons, drawn from SVG path data on a 24 by 24 grid so no icon library is needed. */
object Icons {
    val apps = listOf("M4 4h6.5v6.5H4z", "M13.5 4H20v6.5h-6.5z", "M4 13.5h6.5V20H4z", "M13.5 13.5H20V20h-6.5z")
    val settings = listOf("M4 7h9M17 7h3M4 17h3M11 17h9", "M13 7a2 2 0 1 0 4 0a2 2 0 1 0 -4 0", "M7 17a2 2 0 1 0 4 0a2 2 0 1 0 -4 0")
    val search = listOf("M4 11a7 7 0 1 0 14 0a7 7 0 1 0 -14 0", "M20 20l-4-4")
    val cards = listOf("M9 5h6a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H9a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z", "M3.5 8v8M20.5 8v8")
    val list = listOf("M4 6h16M4 12h16M4 18h16")
    val calendar = listOf("M6.5 5h11A2.5 2.5 0 0 1 20 7.5v10a2.5 2.5 0 0 1-2.5 2.5h-11A2.5 2.5 0 0 1 4 17.5v-10A2.5 2.5 0 0 1 6.5 5z", "M4 10h16M9 3v4M15 3v4")
    val tag = listOf("M4 12V5h7l9 9-7 7z", "M8.5 8.5h.01")
    val developer = listOf("M8 8l-4 4 4 4M16 8l4 4-4 4")
    val publisher = listOf("M4 20V9l8-5 8 5v11z", "M10 20v-6h4v6")
    val platform = listOf("M7 9h10a4 4 0 0 1 4 4v1a3 3 0 0 1-5.4 1.8L15 15H9l-.6.8A3 3 0 0 1 3 14v-1a4 4 0 0 1 4-4z", "M8 11.5v3M6.5 13h3", "M16 12.5h.01M18 13.5h.01")
    val plus = listOf("M12 5v14M5 12h14")
    /** A console with a plus: Add platform. */
    val addPlatform = listOf("M5 12h14a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2z", "M12 3v6M9 6h6")
    /** A star, centred on the grid so it sits in the middle of a round button (the text characters sit low). */
    val star = listOf("M12 3.2l2.6 5.500 6 .8-4.400 4.200 1.100 6-5.300-2.900-5.300 2.900 1.100-6L3.400 9.500l6-.8z")
    val more = listOf("M5 12h.01M12 12h.01M19 12h.01")
    val layers = listOf("M12 4l8 4.5-8 4.5-8-4.5z", "M4 12.5l8 4.5 8-4.5", "M4 16.5l8 4.5 8-4.5")
    val close = listOf("M6 6l12 12M18 6L6 18")
    val back = listOf("M15 5l-7 7 7 7")
    /** Two stacked rounded squares: the Apps button. Different from the grid view icon. */
    val appsStack = listOf("M9 8.5A1.5 1.5 0 0 1 10.5 7h7A1.5 1.5 0 0 1 19 8.5v7a1.5 1.5 0 0 1-1.5 1.5h-7A1.5 1.5 0 0 1 9 15.5z", "M15 17v.5A1.5 1.5 0 0 1 13.5 19h-7A1.5 1.5 0 0 1 5 17.5v-7A1.5 1.5 0 0 1 6.5 9H7")
    val battery = listOf("M8.5 4h7a2 2 0 0 1 2 2v13a2 2 0 0 1-2 2h-7a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z", "M10 4V2.5h4V4")
}

@Composable
fun SvgIcon(paths: List<String>, modifier: Modifier = Modifier, size: Dp = 20.dp, color: Color = LocalPal.current.text, stroke: Float = 1.8f, filled: Boolean = false) {
    val parsed = remember(paths) { paths.map { PathParser().parsePathString(it).toPath() } }
    Canvas(modifier.size(size)) {
        val k = this.size.minDimension / 24f
        scale(k, k, pivot = Offset.Zero) {
            parsed.forEach {
                if (filled) drawPath(it, color)
                drawPath(it, color, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

/** Clock and battery level, refreshed twice a minute. */
@Composable
fun StatusBar() {
    val ctx = LocalContext.current
    val p = LocalPal.current
    var time by remember { mutableStateOf("") }
    var level by remember { mutableStateOf(-1) }
    LaunchedEffect(Unit) {
        while (true) {
            time = android.text.format.DateFormat.getTimeFormat(ctx).format(Date())
            level = batteryLevel(ctx)
            delay(30_000)
        }
    }
    val open = LocalQamOpen.current
    Row(
        (if (open != null) Modifier.clip(RoundedCornerShape(10.dp)).clickable { open() }.padding(horizontal = 6.dp, vertical = 4.dp) else Modifier),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Label(time, size = 15)
        if (level >= 0) {
            BatteryIcon(level, p.text)
            Label("$level%", Modifier.padding(start = 0.dp), 15)
        }
    }
}

/** A battery drawn as an outline that fills up with the charge. It turns red when nearly empty. */
@Composable
private fun BatteryIcon(level: Int, color: androidx.compose.ui.graphics.Color) {
    val frac = (level / 100f).coerceIn(0f, 1f)
    val fill = if (level <= 15) androidx.compose.ui.graphics.Color(0xFFFF6B6B) else color
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 26.dp, height = 13.dp).border(1.5.dp, color, RoundedCornerShape(3.dp)).padding(2.dp)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(frac).background(fill, RoundedCornerShape(1.dp)))
        }
        Box(Modifier.size(width = 2.dp, height = 6.dp).background(color, RoundedCornerShape(topEnd = 1.dp, bottomEnd = 1.dp)))
    }
}

private fun batteryLevel(ctx: Context): Int {
    val i: Intent = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return -1
    val l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val s = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
    return if (l < 0 || s <= 0) -1 else l * 100 / s
}

/** Platform tabs. L1 and R1 switch the platform, and a finger can tap a tab. */
@Composable
fun PlatformTabs(vm: AppViewModel, systems: List<SystemCfg>, activeId: String) {
    val p = LocalPal.current
    val compact = LocalCompact.current
    val state = rememberLazyListState()
    val tabs = vm.cycleIds().map { id ->
        when (id) {
            "__fav" -> id to "Favorites"
            "__recent" -> id to "Recent"
            else -> id to (systems.find { it.id == id }?.let { Catalog.shortName(it) } ?: id)
        }
    }
    val at = tabs.indexOfFirst { it.first == activeId }
    LaunchedEffect(at) { if (at >= 0) state.animateScrollToItem((at - 1).coerceAtLeast(0)) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        val showKeys = !compact || LocalController.current
        if (showKeys) { HintKey("L1", false); Spacer(Modifier.width(4.dp)) }
        // a LazyRow clips to its own bounds, and the focused tab grows 3% with a 2 dp ring: without room around the tabs the outer part of the ring is cut off
        LazyRow(Modifier.weight(1f, fill = false), state = state, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            itemsIndexed(tabs, key = { _, s -> s.first }) { _, tab ->
                val on = tab.first == activeId
                FocusBox(
                    { vm.switchPlatform(tab.first) },
                    Modifier.heightIn(min = 40.dp), RoundedCornerShape(50),
                    background = if (on) p.surface2 else Color.Transparent, elevate = false,
                    onLongClick = { if (!tab.first.startsWith("__")) vm.open(Screen.SystemEdit(tab.first)) },
                ) {
                    Label(tab.second, Modifier.align(Alignment.Center).padding(horizontal = 18.dp), 16, if (on) p.text else p.sub, if (on) FontWeight.SemiBold else FontWeight.Medium)
                }
            }
        }
        if (showKeys) { Spacer(Modifier.width(4.dp)); HintKey("R1", false) }
    }
}

/**
 * The menu behind the Start button: Settings, Switch apps (with root), Change view, the screen's own [extras]
 * (Add game, Platform settings) and Add platform.
 */
fun openMenu(vm: AppViewModel, viewIcon: List<String>?, onView: (() -> Unit)?, extras: List<BarAction> = emptyList()) {
    val rootNow = vm.data.value.settings.rootGranted
    val items = buildList {
        add("Settings"); if (rootNow) add("Switch apps"); if (onView != null) add("Change view")
        extras.forEach { add(it.label) }
        add("Add platform")
    }
    val icons = items.map { n ->
        when (n) {
            "Settings" -> Icons.settings
            "Switch apps" -> Icons.layers
            "Change view" -> viewIcon ?: Icons.apps
            "Add platform" -> Icons.addPlatform
            else -> extras.firstOrNull { it.label == n }?.icon ?: Icons.more
        }
    }
    vm.dialog = Dlg.Pick("Menu", items, -1, icons) { i ->
        when (val n = items[i]) {
            "Settings" -> vm.open(Screen.Settings)
            "Switch apps" -> vm.openSwitcher()
            "Change view" -> onView?.invoke()
            "Add platform" -> vm.dialog = Dlg.AddSystem
            else -> extras.firstOrNull { it.label == n }?.onClick?.invoke()
        }
    }
}

class BarAction(val label: String, val icon: List<String>, val onClick: () -> Unit)

/**
 * The bottom bar. On a wide screen: Apps, the view button, then the controller hints. The extras (Platform settings, Add game) live in the menu.
 * On a narrow screen the same buttons plus Search sit in one row.
 * [viewIcon] null means the screen has no view button. Search is in the top row on a wide screen.
 */
@Composable
fun MainBar(
    vm: AppViewModel, hints: List<Pair<String, String>>, inert: Set<String>,
    viewIcon: List<String>?, onView: (() -> Unit)?, extras: List<BarAction> = emptyList(),
    showApps: Boolean = true,
) {
    val compact = LocalCompact.current
    val apps = BarAction("Apps", Icons.appsStack) { vm.open(Screen.Apps) }
    // Settings, the app switcher, the view and Add platform live behind one menu: the Start button, or this button on a narrow screen.
    val more = BarAction("Menu", Icons.more) { openMenu(vm, viewIcon, onView, extras) }
    val view = if (viewIcon != null && onView != null) BarAction("View", viewIcon, onView) else null
    val search = BarAction("Search", Icons.search) { vm.open(Screen.Search) }
    if (compact && LocalController.current) {
        // a handheld with a small, almost square screen: icon buttons for Apps and Search, then the controller hints that fit
        // (the menu and the view button sit behind Start)
        val room = LocalScreenSize.current.width.value - 32f - (if (showApps) 52f else 0f) - 52f
        Row(Modifier.fillMaxWidth().tourTarget(vm, "bar").height(56.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (showApps) HButton(apps.onClick, icon = apps.icon)
            HButton(search.onClick, Modifier.tourTarget(vm, "search"), icon = search.icon)
            Spacer(Modifier.weight(1f))
            BarHints(vm, fitHints(hints, room), inert)
        }
    } else if (compact) {
        Row(Modifier.fillMaxWidth().tourTarget(vm, "bar").padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOfNotNull(if (showApps) apps else null, search, view).plus(more).forEach {
                HButton(it.onClick, Modifier.weight(1f).tourTarget(vm, it.label.lowercase()), icon = it.icon, label = it.label, stacked = true, size = 56.dp)
            }
        }
    } else {
        val room = LocalScreenSize.current.width.value - 56f - (if (showApps) 114f else 0f) - (if (view != null) 52f else 0f) - 8f
        Row(Modifier.fillMaxWidth().tourTarget(vm, "bar").height(56.dp).padding(horizontal = 28.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (showApps) HButton(apps.onClick, Modifier.tourTarget(vm, "apps"), icon = apps.icon, label = apps.label)
            if (view != null) HButton(view.onClick, icon = view.icon)
            Spacer(Modifier.weight(1f))
            BarHints(vm, fitHints(hints, room), inert)
        }
    }
}

/** The controller hints of the bottom bar. The tour can ring them as one group; the space after the last one stays outside. */
@Composable
private fun BarHints(vm: AppViewModel, hints: List<Pair<String, String>>, inert: Set<String>) {
    Row(Modifier.tourTarget(vm, "hints"), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HintItems(hints, inert)
    }
}

/** Date, genre, developer and publisher as small label and value columns. */
@Composable
fun MetaColumns(items: List<Pair<String, String>>, size: Int = 16) {
    val p = LocalPal.current
    Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
        items.forEach { (k, v) ->
            Column {
                Label(k, size = 12, color = p.sub)
                Label(v, size = size)
            }
        }
    }
}

/** The same details as one line with small icons, for a selected list row. */
@Composable
fun MetaLine(items: List<Pair<List<String>, String>>) {
    val p = LocalPal.current
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        items.forEach { (icon, v) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                SvgIcon(icon, size = 15.dp, color = p.sub, stroke = 1.8f)
                Label(v, size = 14, color = p.sub)
            }
        }
    }
}

fun agoText(ms: Long): String {
    if (ms <= 0) return ""
    val m = (System.currentTimeMillis() - ms) / 60_000
    return when {
        m < 1 -> "just now"
        m < 60 -> "$m min ago"
        m < 60 * 24 -> (m / 60).toString() + " h ago"
        else -> (m / (60 * 24)).toString() + " d ago"
    }
}
