package app.cairn.frontend.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.cairn.frontend.AppViewModel
import app.cairn.frontend.RunningApp
import kotlinx.coroutines.delay

/**
 * The app switcher, only reachable once root is granted. A row of cards, one per running app, each with its last screen
 * and a separate Close button below it. A on the card switches to the app, A on Close stops it, Close all is in the bar.
 */
@Composable
fun SwitcherScreen(vm: AppViewModel) {
    val p = LocalPal.current
    val compact = LocalCompact.current
    val list = vm.running
    val reqs = remember { HashMap<Int, FocusRequester>() }
    // 0 on a card, 1 on a Close button, 2 on Close all: A does something different on each, and the hint says which
    var kind by remember { mutableStateOf(0) }
    var focusAfter by remember { mutableStateOf(-1) }

    LaunchedEffect(vm.runningState) {
        if (vm.runningState == 2 && list.isNotEmpty()) { delay(120); runCatching { reqs[0]?.requestFocus() } }
    }
    LaunchedEffect(list.size) {
        if (focusAfter >= 0 && list.isNotEmpty()) {
            delay(120)
            runCatching { reqs[focusAfter.coerceAtMost(list.lastIndex)]?.requestFocus() }
            focusAfter = -1
        }
    }

    val aHint = when (kind) { 1 -> "Close"; 2 -> "Close all"; else -> "Switch to" }
    val hints = listOf("A" to aHint, "B" to "Back")

    Frame(
        "Running apps", hints,
        headerCenter = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Label("Running apps", size = 26, weight = FontWeight.SemiBold)
                if (vm.runningState == 2) SubLabel(list.size.toString() + " open", maxLines = 1)
            }
        },
        status = true,
        hasTrailing = false,
        bar = {
            Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = if (compact) 16.dp else 28.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                FocusBox({ vm.confirmCloseAll() }, Modifier.heightIn(min = 44.dp), RoundedCornerShape(50), background = Color(0x33FF6B6B), onFocus = { kind = 2 }) {
                    Label("Close all", Modifier.padding(horizontal = 20.dp, vertical = 11.dp).align(Alignment.Center), 16, Color(0xFFFF8A8A), FontWeight.Medium)
                }
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End) { if (!compact) HintItems(hints) }
            }
        },
    ) {
        when {
            vm.runningState == 1 -> EmptyState("Looking for running apps…", "This takes a moment.")
            vm.runningState == 3 -> EmptyState("Root did not answer", "Check that Cairn is allowed in Magisk, then try again.") {
                CButton("Try again", { vm.requestRoot { ok -> if (ok) vm.loadRunning() } }, primary = true)
            }
            list.isEmpty() -> EmptyState("No other apps are open", "Apps you start show up here.")
            else -> {
                val w = if (compact) 190.dp else 206.dp
                LazyRow(
                    Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = sidePad(), vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    itemsIndexed(list, key = { _, a -> a.pkg }) { i, a ->
                        Column(Modifier.width(w), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            AppCard(a, Modifier.focusRequester(reqs.getOrPut(i) { FocusRequester() }), { kind = 0 }) { vm.openApp(a.pkg) }
                            FocusBox(
                                { focusAfter = i; vm.closeRunning(a) },
                                Modifier.fillMaxWidth().heightIn(min = 44.dp), RoundedCornerShape(50), background = p.surface, onFocus = { kind = 1 },
                            ) {
                                Row(Modifier.align(Alignment.Center).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SvgIcon(Icons.close, size = 18.dp)
                                    Label("Close", size = 15, weight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppCard(a: RunningApp, modifier: Modifier, onFocus: () -> Unit, onOpen: () -> Unit) {
    val p = LocalPal.current
    FocusBox(onOpen, modifier.fillMaxWidth(), RoundedCornerShape(20.dp), background = p.surface, onFocus = onFocus) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(a.pkg, 28.dp)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Label(a.label, size = 15, weight = FontWeight.SemiBold, maxLines = 1)
                    if (a.ago.isNotBlank()) SubLabel(a.ago, size = 12, maxLines = 1)
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(116.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF0E1014)), contentAlignment = Alignment.Center) {
                val shot = a.shot
                if (shot != null) {
                    val img = remember(shot) { shot.asImageBitmap() }
                    Image(img, contentDescription = a.label, contentScale = if (shot.width >= shot.height) ContentScale.Crop else ContentScale.Fit, modifier = Modifier.fillMaxSize())
                } else {
                    AppIcon(a.pkg, 48.dp)
                }
            }
            Spacer(Modifier.height(8.dp))
            if (a.memory.isNotBlank()) Pill(a.memory) else Spacer(Modifier.height(22.dp))
        }
    }
}
