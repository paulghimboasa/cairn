package app.cairn.frontend.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.cairn.frontend.AppData
import app.cairn.frontend.AppViewModel
import app.cairn.frontend.Screen
import coil.compose.AsyncImage
import java.io.File

@Composable
fun AppRoot(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    CairnTheme(d) {
        val p = LocalPal.current
        BoxWithConstraints(Modifier.fillMaxSize().background(p.bg)) {
            val base = LocalDensity.current
            val heightPx = with(base) { maxHeight.toPx() }
            val factor = listOf(0.9f, 1f, 1.12f)[d.settings.uiSize.coerceIn(0, 2)]
            // 1 dp is 1/540 of the screen height, so every screen is laid out like the 960 x 540 mockup.
            val scaled = Density(heightPx / 540f * factor, 1f)
            CompositionLocalProvider(LocalDensity provides scaled) {
                val canBack = vm.stack.size > 1 && vm.dialog == null
                CompositionLocalProvider(LocalBack provides (if (canBack) ({ vm.back(); Unit }) else null)) {
                Box(Modifier.fillMaxSize()) {
                    Backdrop(d)
                    BackHandler(enabled = vm.canBack()) { vm.back() }
                    Crossfade(vm.current, animationSpec = tween(if (d.settings.animations) 180 else 0), label = "screen") { s ->
                        ScreenSwitch(vm, s)
                    }
                    DialogHost(vm)
                    Overlays(vm)
                    AnimatedVisibility(vm.splash, enter = fadeIn(), exit = fadeOut(tween(250))) { Splash() }
                }
                }
            }
        }
    }
}

@Composable
private fun ScreenSwitch(vm: AppViewModel, s: Screen) {
    when (s) {
        is Screen.Platforms -> PlatformsScreen(vm)
        is Screen.Games -> GamesScreen(vm, s)
        is Screen.Apps -> AppsScreen(vm)
        is Screen.Search -> SearchScreen(vm)
        is Screen.Settings -> SettingsScreen(vm)
        is Screen.SystemEdit -> SystemEditScreen(vm, s.systemId)
        is Screen.LaunchEdit -> LaunchEditScreen(vm, s.systemId)
        is Screen.FirstRun -> FirstRunScreen(vm)
    }
}

@Composable
private fun Backdrop(d: AppData) {
    val img = d.settings.bgImage?.let { File(it) }?.takeIf { it.exists() } ?: return
    val p = LocalPal.current
    Box(Modifier.fillMaxSize()) {
        AsyncImage(
            model = img, contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().blur(d.settings.bgBlur.dp),
        )
        Box(Modifier.fillMaxSize().background(p.bg.copy(alpha = if (p.dark) 0.72f else 0.78f)))
    }
}

@Composable
private fun Splash() {
    val p = LocalPal.current
    Box(Modifier.fillMaxSize().background(p.bg), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Mark(88.dp)
            Label("Cairn", size = 28, weight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun Overlays(vm: AppViewModel) {
    val p = LocalPal.current
    val launching = vm.launching
    val busy = vm.busy
    val toast = vm.toast
    val update = vm.update

    LaunchedEffect(update?.version) {
        if (update != null && update.newer) vm.say("Version " + update.version + " is available. See Settings, Updates and info.")
    }

    AnimatedVisibility(launching != null, enter = fadeIn(tween(160)), exit = fadeOut(tween(160))) {
        Box(Modifier.fillMaxSize().background(p.bg.copy(alpha = 0.92f)), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Mark(64.dp)
                Label("Starting", size = 14, color = p.sub)
                Label(launching ?: "", size = 24, weight = FontWeight.SemiBold, maxLines = 2)
            }
        }
    }
    AnimatedVisibility(busy != null && launching == null, enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.padding(top = 18.dp).clip(RoundedCornerShape(50)).background(p.surface2).padding(horizontal = 18.dp, vertical = 8.dp)) {
                Label(busy ?: "", size = 15)
            }
        }
    }
    AnimatedVisibility(toast != null, enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Box(Modifier.padding(bottom = 48.dp).clip(RoundedCornerShape(14.dp)).background(p.surface2).padding(horizontal = 18.dp, vertical = 10.dp)) {
                Label(toast ?: "", size = 15, maxLines = 3)
            }
        }
    }
}
