package app.cairn.frontend.ui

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
import app.cairn.frontend.Dlg
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import app.cairn.frontend.AppViewModel
import app.cairn.frontend.Catalog
import app.cairn.frontend.Screen
import app.cairn.frontend.SystemCfg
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
    val more = listOf("M5 12h.01M12 12h.01M19 12h.01")
    val layers = listOf("M12 4l8 4.5-8 4.5-8-4.5z", "M4 12.5l8 4.5 8-4.5", "M4 16.5l8 4.5 8-4.5")
    val close = listOf("M6 6l12 12M18 6L6 18")
    val battery = listOf("M8.5 4h7a2 2 0 0 1 2 2v13a2 2 0 0 1-2 2h-7a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z", "M10 4V2.5h4V4")
}

@Composable
fun SvgIcon(paths: List<String>, modifier: Modifier = Modifier, size: Dp = 20.dp, color: Color = LocalPal.current.text, stroke: Float = 1.8f) {
    val parsed = remember(paths) { paths.map { PathParser().parsePathString(it).toPath() } }
    Canvas(modifier.size(size)) {
        val k = this.size.minDimension / 24f
        scale(k, k, pivot = Offset.Zero) {
            parsed.forEach { drawPath(it, color, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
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
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
        if (!compact) { HintKey("L1", false); Spacer(Modifier.width(8.dp)) }
        LazyRow(Modifier.weight(1f, fill = false), state = state, horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            itemsIndexed(tabs, key = { _, s -> s.first }) { _, tab ->
                val on = tab.first == activeId
                Box(
                    Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(50))
                        .background(if (on) p.surface2 else Color.Transparent)
                        .pointerInput(tab.first) { detectTapGestures(onTap = { vm.switchPlatform(tab.first) }, onLongPress = { if (!tab.first.startsWith("__")) vm.open(Screen.SystemEdit(tab.first)) }) }
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Label(tab.second, size = 16, color = if (on) p.text else p.sub, weight = if (on) FontWeight.SemiBold else FontWeight.Medium)
                }
            }
        }
        if (!compact) { Spacer(Modifier.width(8.dp)); HintKey("R1", false) }
    }
}

class BarAction(val label: String, val icon: List<String>, val onClick: () -> Unit)

@Composable
private fun BarButton(a: BarAction, labelled: Boolean, modifier: Modifier = Modifier) {
    val p = LocalPal.current
    FocusBox(a.onClick, modifier.heightIn(min = 44.dp).widthIn(min = 44.dp), RoundedCornerShape(50), background = p.surface) {
        Row(Modifier.padding(horizontal = if (labelled) 16.dp else 11.dp).align(Alignment.Center), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SvgIcon(a.icon)
            if (labelled) Label(a.label, size = 15, weight = FontWeight.Medium)
        }
    }
}

@Composable
private fun NavButton(a: BarAction, modifier: Modifier) {
    val p = LocalPal.current
    FocusBox(a.onClick, modifier.heightIn(min = 56.dp), RoundedCornerShape(16.dp), background = p.surface) {
        Column(Modifier.align(Alignment.Center).padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            SvgIcon(a.icon)
            Label(a.label, size = 12, color = p.sub)
        }
    }
}

/**
 * The bottom bar. On a wide screen: Apps and Settings, then view and search as icons, then the extras,
 * with the controller hints on the right. On a narrow screen: one row of equal buttons.
 */
@Composable
fun MainBar(
    vm: AppViewModel, hints: List<Pair<String, String>>, inert: Set<String>,
    viewIcon: List<String>, onView: () -> Unit, extras: List<BarAction> = emptyList(),
) {
    val p = LocalPal.current
    val compact = LocalCompact.current
    val apps = BarAction("Apps", Icons.apps) { vm.open(Screen.Apps) }
    // Settings, the app switcher and Add platform live behind one button
    val rootNow = vm.data.collectAsState().value.settings.rootGranted
    val more = BarAction("More", Icons.more) {
        val items = buildList {
            add("Settings"); if (rootNow) add("Switch apps"); add("Change view"); add("Add platform")
        }
        vm.dialog = Dlg.Pick("More", items, -1) { i ->
            when (items[i]) {
                "Settings" -> vm.open(Screen.Settings)
                "Switch apps" -> vm.openSwitcher()
                "Change view" -> onView()
                else -> vm.dialog = Dlg.AddSystem
            }
        }
    }
    val view = BarAction("View", viewIcon, onView)
    val search = BarAction("Search", Icons.search) { vm.open(Screen.Search) }
    if (compact) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (listOf(view, search, apps, more) + extras).forEach { NavButton(it, Modifier.weight(1f)) }
        }
    } else {
        Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 28.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BarButton(apps, true)
            BarButton(view, false)
            BarButton(search, false)
            BarButton(more, false)
            extras.forEach { BarButton(it, true) }
            Spacer(Modifier.weight(1f))
            HintItems(hints, inert)
        }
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
