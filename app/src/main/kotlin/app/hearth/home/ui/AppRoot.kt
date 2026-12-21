package app.hearth.home.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.hearth.home.Sounds
import app.hearth.home.AppData
import app.hearth.home.AppViewModel
import app.hearth.home.BuildConfig
import app.hearth.home.Screen
import coil.compose.AsyncImage
import java.io.File

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun AppRoot(vm: AppViewModel) {
    val d by vm.data.collectAsState()
    val ctxPack = androidx.compose.ui.platform.LocalContext.current.applicationContext
    LaunchedEffect(d.settings.iconPack) { app.hearth.home.IconPacks.use(ctxPack, d.settings.iconPack) }
    val actCtx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(d.settings.keepAwake) {
        var c: android.content.Context = actCtx
        while (c is android.content.ContextWrapper && c !is android.app.Activity) c = c.baseContext
        (c as? android.app.Activity)?.window?.let { w ->
            if (d.settings.keepAwake) w.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) else w.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
    // tells the Starting screen when another app has taken over the display (see AppViewModel.hostStopped)
    val lifeOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifeOwner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_STOP) vm.hostStopped = true
            if (e == androidx.lifecycle.Lifecycle.Event.ON_START) vm.hostStopped = false
        }
        lifeOwner.lifecycle.addObserver(obs)
        onDispose { lifeOwner.lifecycle.removeObserver(obs) }
    }
    // the first-start tour waits until the setup splash is over, then opens once
    val tourReady = vm.tourPending && !vm.setupSplash && !vm.splash && vm.dialog == null && vm.current !is Screen.FirstRun && !vm.qam
    LaunchedEffect(tourReady) {
        if (tourReady) {
            kotlinx.coroutines.delay(700)
            if (vm.tourPending && vm.dialog == null && !vm.setupSplash) vm.startTour()
        }
    }
    // the tour of the Quick Access Menu: once, on the home screen, after the first tour
    val qamTourReady = vm.qamTourDue() && !vm.setupSplash && !vm.splash && vm.dialog == null && !vm.qam && vm.busy == null &&
        (vm.current is Screen.Platforms || vm.current is Screen.Games)
    LaunchedEffect(qamTourReady) {
        if (qamTourReady) {
            kotlinx.coroutines.delay(700)
            if (vm.qamTourDue() && vm.dialog == null && !vm.qam) vm.startQamTour()
        }
    }
    // one-time tips: no artwork yet (after the covers had time to arrive), no emulator for a platform
    val tipIdle = vm.dialog == null && vm.busy == null && vm.launching == null && !vm.tourPending && !vm.setupSplash && !vm.splash
    LaunchedEffect(tipIdle, vm.emuChecked, vm.current, d.settings.tourDone, d.settings.tipArtDone, d.settings.tipEmuDone, vm.libraryEmpty()) {
        if (!tipIdle) return@LaunchedEffect
        kotlinx.coroutines.delay(3000)
        vm.nextTip(false)?.let { vm.dialog = it; return@LaunchedEffect }
        kotlinx.coroutines.delay(25000)
        vm.nextTip(true)?.let { vm.dialog = it }
    }
    val qamOpen: (() -> Unit)? = if (BuildConfig.QAM && d.settings.qam) ({ vm.toggleQam() }) else null
    HearthTheme(d) {
        val p = LocalPal.current
        // a simulated screen shape (Settings, System) is drawn centred on black
        val sim = SimScreens.units(d.settings.simScreen)
        BoxWithConstraints(Modifier.fillMaxSize().background(if (sim != null) Color.Black else p.bg)) {
            val base = LocalDensity.current
            val heightPx = with(base) { maxHeight.toPx() }
            val widthPx = with(base) { maxWidth.toPx() }
            val ctxSnd = androidx.compose.ui.platform.LocalContext.current
            androidx.compose.runtime.LaunchedEffect(Unit) { Sounds.init(ctxSnd.applicationContext) }
            Sounds.enabled = d.settings.uiSounds
            Sounds.style = d.settings.uiSoundStyle.coerceIn(0, 2)
            // One layout unit is a fixed share of the SHORT side (about 1/420), so text and buttons keep the same
            // physical size in portrait and landscape. The result stays close to the device's own density.
            // The numbers live in ScaleSpec, which Cauldron shares.
            val shortDp = minOf(widthPx, heightPx) / base.density
            val ratio = (shortDp / ScaleSpec.REF_SHORT_DP).coerceIn(ScaleSpec.RATIO_MIN, ScaleSpec.RATIO_MAX)
            // a simulated screen has its size set in units, and the unit size is chosen so that box fits the real screen
            val pxPerUnit = if (sim != null) minOf(widthPx / sim.first, heightPx / sim.second) else base.density * ratio * ScaleSpec.FACTOR
            val unitsW = sim?.first ?: (widthPx / pxPerUnit)
            val unitsH = sim?.second ?: (heightPx / pxPerUnit)
            val scaled = Density(pxPerUnit, 1f)
            val compact = unitsW < ScaleSpec.COMPACT_BELOW
            val upright = unitsH > unitsW * ScaleSpec.UPRIGHT_RATIO
            val controller = when (d.settings.controllerMode) { 1 -> true; 2 -> false; else -> vm.controller }
            // Every scrolling list leaves a little air around the focused item, so its ring is never cut off by an edge or a bar.
            val margin = 12f * pxPerUnit
            val airSpec = androidx.compose.runtime.remember(margin) {
                object : androidx.compose.foundation.gestures.BringIntoViewSpec {
                    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                        val end = offset + size
                        return when {
                            size + 2 * margin > containerSize -> offset
                            offset < margin -> offset - margin
                            end > containerSize - margin -> end - (containerSize - margin)
                            else -> 0f
                        }
                    }
                }
            }
            CompositionLocalProvider(
                LocalDensity provides scaled, LocalCompact provides compact, LocalQamOpen provides qamOpen,
                LocalUpright provides upright,
                LocalDarkenIcons provides d.settings.darkenIcons,
                LocalTourMark provides androidx.compose.runtime.remember(vm) { { key: String -> Modifier.tourTarget(vm, key) } },
                LocalController provides controller,
                LocalScreenSize provides androidx.compose.ui.unit.DpSize(unitsW.dp, unitsH.dp),
                androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides airSpec,
            ) {
                val canBack = (vm.stack.size > 1 || vm.settingsDetail) && vm.dialog == null
                CompositionLocalProvider(LocalBack provides (if (canBack) ({ vm.back(); Unit }) else null)) {
                val screen: @Composable () -> Unit = {
                Box(Modifier.fillMaxSize()) {
                    Backdrop(d)
                    FireWarmth()
                    BackHandler(enabled = vm.canBack()) { vm.back() }
                    Crossfade(vm.current, animationSpec = tween(if (d.settings.animations) 180 else 0), label = "screen") { s ->
                        ScreenSwitch(vm, s)
                    }
                    QamPanel(vm)
                    // a swipe in from the middle of the right edge opens the Quick Access Menu. Android uses the same swipe for Back,
                    // so this part of the edge is excluded from its gesture; Android allows at most 200 units of height per edge
                    if (BuildConfig.QAM && d.settings.qam && !vm.qam && vm.current !is Screen.FirstRun) {
                        Box(
                            Modifier.align(Alignment.CenterEnd).height(200.dp).width(14.dp).tourTarget(vm, "qam-edge")
                                .systemGestureExclusion().pointerInput(Unit) {
                                var dx = 0f
                                detectHorizontalDragGestures(
                                    onDragStart = { dx = 0f }, onDragEnd = { if (dx < -40f) vm.toggleQam() }, onHorizontalDrag = { _: androidx.compose.ui.input.pointer.PointerInputChange, a: Float -> dx += a },
                                )
                            },
                        )
                    }
                    DialogHost(vm)
                    Overlays(vm)
                    if (vm.setupSplash) SetupSplash(vm)
                    AnimatedVisibility(vm.splash, enter = fadeIn(), exit = fadeOut(tween(250))) { Splash() }
                }
                }
                if (sim != null) {
                    Box(Modifier.fillMaxSize()) {
                        Box(Modifier.align(Alignment.Center).size(unitsW.dp, unitsH.dp).clipToBounds().background(p.bg)) { screen() }
                        Box(Modifier.align(Alignment.TopEnd).padding(6.dp).clip(RoundedCornerShape(50)).background(p.accent).padding(horizontal = 10.dp, vertical = 3.dp)) {
                            Label("Simulating " + SimScreens.names[d.settings.simScreen.coerceIn(0, SimScreens.names.lastIndex)], size = 11, color = p.onAccent)
                        }
                    }
                } else screen()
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
        is Screen.Switcher -> SwitcherScreen(vm)
        is Screen.Settings -> SettingsScreen(vm)
        is Screen.SystemEdit -> SystemEditScreen(vm, s.systemId)
        is Screen.LaunchEdit -> LaunchEditScreen(vm, s.systemId)
        is Screen.FirstRun -> FirstRunScreen(vm)
        is Screen.Game -> GamePageScreen(vm, s.gameId)
    }
}

@Composable
private fun Backdrop(d: AppData) {
    if (d.settings.gameStyle != 0) return // Showcase draws its own backgrounds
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
            Label("Hearth", size = 28, weight = FontWeight.SemiBold)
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

    // The Starting screen is laid out exactly like the first picture of Cauldron's own Starting screen (solid background, same sizes,
    // the same free room under the title where Cauldron shows its loading bar), so when Cauldron opens nothing seems to move.
    AnimatedVisibility(launching != null, enter = fadeIn(tween(160)), exit = fadeOut(tween(160))) {
        Box(Modifier.fillMaxSize().background(p.bg), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Mark(64.dp)
                Label("Starting", size = 14, color = p.sub)
                Label(launching ?: "", size = 24, weight = FontWeight.SemiBold, maxLines = 2)
                Spacer(Modifier.height(24.dp))
            }
        }
    }
    AnimatedVisibility(busy != null && launching == null, enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.padding(top = 18.dp).lift(8.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(p.surface2).padding(horizontal = 18.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Label(busy ?: "", size = 15)
                    if (vm.stoppable) {
                        Label("Stop (B)", Modifier.clip(RoundedCornerShape(50)).clickable { vm.stopFetch() }.padding(horizontal = 6.dp, vertical = 2.dp), 15, p.accent, FontWeight.SemiBold)
                    }
                }
            }
        }
    }
    AnimatedVisibility(toast != null, enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Box(Modifier.padding(bottom = 48.dp).lift(8.dp, RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp)).background(p.surface2).padding(horizontal = 18.dp, vertical = 10.dp)) {
                Label(toast ?: "", size = 15, maxLines = 3)
            }
        }
    }
}
