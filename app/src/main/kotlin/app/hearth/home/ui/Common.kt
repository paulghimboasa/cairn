package app.hearth.home.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import app.hearth.home.AppViewModel
import app.hearth.home.InputBus
import app.hearth.home.Pad
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import java.io.File

/** Gives a controller something to be on as soon as a screen appears. */
@Composable
fun rememberAutoFocus(key: Any? = Unit): FocusRequester {
    val fr = remember { FocusRequester() }
    LaunchedEffect(key) {
        delay(80)
        runCatching { fr.requestFocus() }
    }
    return fr
}

/** Listens for the controller buttons that Compose does not handle (L1, R1, X, Y and so on). */
@Composable
fun PadEffect(vm: AppViewModel, onPad: (Pad) -> Unit) {
    val handler by rememberUpdatedState(onPad)
    LaunchedEffect(Unit) {
        InputBus.events.collect { if (vm.dialog == null && vm.busy == null && vm.launching == null && !vm.qam) handler(it) }
    }
}

fun ratioValue(r: String): Float {
    val parts = r.split(":")
    val w = parts.getOrNull(0)?.toFloatOrNull() ?: 3f
    val h = parts.getOrNull(1)?.toFloatOrNull() ?: 4f
    return if (h == 0f) 0.75f else w / h
}

/**
 * A cover in a box of the given shape. With [uniform] the box shape wins over the picture: portrait pictures are cropped to fill it,
 * wide and square ones are fitted inside so nothing important is cut off.
 */
@Composable
fun CoverArt(file: File?, title: String, ratio: String, modifier: Modifier = Modifier, uniform: Boolean = false) {
    val p = LocalPal.current
    var imgRatio by remember(file) { androidx.compose.runtime.mutableFloatStateOf(0f) }
    Box(
        modifier.aspectRatio(ratioValue(ratio)).lift(3.dp, RoundedCornerShape(10.dp)).clip(RoundedCornerShape(10.dp)).background(p.surface2),
        contentAlignment = Alignment.Center,
    ) {
        if (file != null) {
            val fit = uniform && imgRatio > 0.95f && kotlin.math.abs(imgRatio - ratioValue(ratio)) > 0.12f
            AsyncImage(
                model = file, contentDescription = title,
                contentScale = if (fit) ContentScale.Fit else ContentScale.Crop,
                onSuccess = { st ->
                    val sz = st.painter.intrinsicSize
                    if (sz.width > 0f && sz.height > 0f && sz.width.isFinite() && sz.height.isFinite()) imgRatio = sz.width / sz.height
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Label(title.take(1).uppercase(), size = 30, color = LocalPal.current.accent, weight = FontWeight.SemiBold)
                Label(title, size = 12, color = LocalPal.current.sub, maxLines = 3)
            }
        }
    }
}

/** An app icon, and whether it is a light outline (almost all of it white or very light grey, with a see-through background). */
private class LoadedIcon(val image: androidx.compose.ui.graphics.ImageBitmap, val lightOutline: Boolean)

private val iconCache = android.util.LruCache<String, LoadedIcon>(150)

/**
 * True for icons such as the white line icons of some icon packs: at least a fifth of the icon is see-through and nine in ten of
 * the visible pixels are white or very light grey. Coloured icons and icons on a white tile never count.
 */
internal fun isLightOutline(bmp: android.graphics.Bitmap): Boolean = runCatching {
    val b = if (bmp.config == android.graphics.Bitmap.Config.HARDWARE) bmp.copy(android.graphics.Bitmap.Config.ARGB_8888, false) else bmp
    val w = b.width
    val h = b.height
    val px = IntArray(w * h)
    b.getPixels(px, 0, w, 0, 0, w, h)
    var clear = 0
    var seen = 0
    var light = 0
    for (c in px) {
        val a = (c ushr 24) and 255
        if (a < 40) { clear++; continue }
        seen++
        val r = (c shr 16) and 255
        val g = (c shr 8) and 255
        val bl = c and 255
        if (minOf(r, g, bl) >= 200 && maxOf(r, g, bl) - minOf(r, g, bl) <= 30) light++
    }
    seen > 0 && clear * 5 >= px.size && light * 10 >= seen * 9
}.getOrDefault(false)

@Composable
fun AppIcon(pkg: String, size: Dp) {
    val ctx = LocalContext.current
    val p = LocalPal.current
    // icons load in the background, so scrolling the app list never waits on the package manager
    val pack = app.hearth.home.IconPacks.active
    val key = "$pack|$pkg"
    val darken = LocalDarkenIcons.current
    val bmp by androidx.compose.runtime.produceState<LoadedIcon?>(iconCache.get(key), key) {
        if (value == null) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                // the icon pack's icon when it has one, else the app's own
                val themed = app.hearth.home.IconPacks.icon(ctx, pkg)
                runCatching {
                    val raw = themed ?: ctx.packageManager.getApplicationIcon(pkg).toBitmap(128, 128)
                    LoadedIcon(raw.asImageBitmap(), isLightOutline(raw))
                }.getOrNull()
            }
            value?.let { iconCache.put(key, it) }
        }
    }
    val b = bmp
    if (b != null) {
        // a white outline would vanish on the light background, so it is drawn in the text colour there
        val tint = if (!p.dark && darken && b.lightOutline) androidx.compose.ui.graphics.ColorFilter.tint(p.text) else null
        Image(b.image, contentDescription = null, modifier = Modifier.size(size), colorFilter = tint)
    } else {
        Box(Modifier.size(size).clip(RoundedCornerShape(12.dp)).background(p.surface2))
    }
}

@Composable
fun EmptyState(title: String, body: String, content: @Composable () -> Unit = {}) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Label(title, size = 22, weight = FontWeight.SemiBold)
            SubLabel(body, Modifier.padding(horizontal = 40.dp), 16, 4)
            content()
        }
    }
}

/** The Hearth mark: a fireplace arch made of tiles with a flame. [flame] scales the flame from 0 (cold) to 1 (full). */
@Composable
fun Mark(size: Dp, flame: Float = 1f) {
    // Firelight: the logo in one colour, white (dark brown on Light), from the shared kit
    LocalPal.current.fire?.let { f ->
        app.hearth.home.ui.firelight.FireMark(app.hearth.home.ui.firelight.FireApp.Hearth, f, size, flame = flame)
        return
    }
    Box(Modifier.size(size)) {
        androidx.compose.foundation.Image(
            androidx.compose.ui.res.painterResource(app.hearth.home.R.drawable.ic_mark_arch),
            contentDescription = "Hearth",
            modifier = Modifier.fillMaxSize(),
        )
        if (flame > 0f) androidx.compose.foundation.Image(
            androidx.compose.ui.res.painterResource(app.hearth.home.R.drawable.ic_mark_flame),
            contentDescription = null,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = flame; scaleY = flame
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 37f / 48f)
                alpha = (0.55f + 0.45f * flame).coerceIn(0f, 1f)
            },
        )
    }
}
