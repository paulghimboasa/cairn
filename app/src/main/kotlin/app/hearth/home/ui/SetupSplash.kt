package app.hearth.home.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.hearth.home.Sounds
import kotlinx.coroutines.delay

/** One stone of the arch, as an SVG path in the 48 x 48 logo box. [group] is the order the stones are set in. */
private class Stone(val d: String, val color: Long, val group: Int)

private val stones = listOf(
    Stone("M7.000 21.100A17 17 0 0 1 9.322 13.423L12.670 15.625A13 13 0 0 0 11.000 21.100Z", 0xFFFFB454, 2),
    Stone("M10.311 11.920A17 17 0 0 1 16.450 6.769L18.037 10.448A13 13 0 0 0 13.659 14.122Z", 0xFFFFB454, 3),
    Stone("M17.825 5.412A17.7 17.7 0 0 1 30.175 5.412L28.032 10.380A12.3 12.3 0 0 0 19.968 10.380Z", 0xFFFF7A45, 4),
    Stone("M31.550 6.769A17 17 0 0 1 37.689 11.920L34.341 14.122A13 13 0 0 0 29.963 10.448Z", 0xFFFFB454, 3),
    Stone("M38.678 13.423A17 17 0 0 1 41.000 21.100L37.000 21.100A13 13 0 0 0 35.330 15.625Z", 0xFFFFB454, 2),
    Stone("M7.000,22.900H11.000V31.550H7.000Z", 0xFFFFB454, 1),
    Stone("M37.000,22.900H41.000V31.550H37.000Z", 0xFFFFB454, 1),
    Stone("M7.000,33.350H11.000V42.000H7.000Z", 0xFFFFB454, 0),
    Stone("M37.000,33.350H41.000V42.000H37.000Z", 0xFFFFB454, 0),
)

/** Position of [t] between [a] and [b], from 0 to 1. All times are in percent of the whole splash. */
private fun seg(t: Float, a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f)

private const val SPLASH_MS = 5200

/**
 * The splash that plays once after the setup: the stones are set one group at a time, an ember lights, the flame opens and
 * "Hearth" appears, then everything fades into the home screen. Any button or a tap skips it.
 */
@Composable
fun SetupSplash(vm: app.hearth.home.AppViewModel) {
    val p = LocalPal.current
    val clock = remember { Animatable(0f) }
    val paths = remember { stones.map { PathParser().parsePathString(it.d).toPath() } }
    val flick by rememberInfiniteTransition(label = "flick").animateFloat(
        0.97f, 1.04f, infiniteRepeatable(tween(350, easing = LinearEasing), RepeatMode.Reverse), label = "flick",
    )
    LaunchedEffect(Unit) { clock.animateTo(100f, tween(SPLASH_MS, easing = LinearEasing)); vm.endSetupSplash() }
    // the sounds follow the same timeline as the picture (the splash is 52 ms per percent)
    LaunchedEffect(Unit) {
        var at = 0f
        suspend fun cue(percent: Float, action: () -> Unit) { delay(((percent - at) * SPLASH_MS / 100f).toLong().coerceAtLeast(0)); at = percent; action() }
        for (k in 0..4) cue((4 + 7 * k) * 0.8f + 1f) { Sounds.stone() }
        cue(29f) { Sounds.crackle() }
        cue(32f) { Sounds.ignite() }
    }
    val t = clock.value
    val flameScale = when {
        t < 29f -> 0.18f
        t < 32f -> 0.18f + 0.10f * seg(t, 29f, 32f)
        t < 45f -> 0.28f + 0.82f * seg(t, 32f, 45f)
        t < 50f -> 1.10f - 0.10f * seg(t, 45f, 50f)
        else -> 1f
    }
    val fade = 1f - seg(t, 84f, 99f)
    val flameAlpha = (if (t < 29f) 0f else seg(t, 29f, 32f)) * fade
    val glowAlpha = seg(t, 30f, 53f) * (1f - seg(t, 84f, 100f))
    val wordAlpha = seg(t, 50f, 59f) * fade
    val byAlpha = seg(t, 58f, 65f) * 0.85f * fade
    Box(
        Modifier.fillMaxSize().background(p.bg.copy(alpha = 1f - seg(t, 90f, 100f))).pointerInput(Unit) { detectTapGestures { vm.endSetupSplash() } },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(420.dp).alpha(glowAlpha).background(Brush.radialGradient(listOf(p.accent.copy(alpha = 0.25f), Color(0xFFFF7A45).copy(alpha = 0.08f), Color.Transparent))),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(210.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val u = size.width / 48f
                    stones.forEachIndexed { i, s ->
                        val start = (4 + 7 * s.group) * 0.8f
                        val a = seg(t, start, start + 4f) * fade
                        val dy = -3f * (1f - seg(t, start, start + 4f))
                        withTransform({ translate(0f, dy * u); scale(u, u, pivot = Offset.Zero) }) {
                            drawPath(paths[i], Color(s.color), alpha = a)
                        }
                    }
                }
                Image(
                    androidx.compose.ui.res.painterResource(app.hearth.home.R.drawable.ic_mark_flame),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        scaleX = flameScale; scaleY = flameScale * flick
                        transformOrigin = TransformOrigin(0.5f, 37f / 48f)
                        alpha = flameAlpha
                    },
                )
            }
            Spacer(Modifier.height(4.dp))
            Box(Modifier.alpha(wordAlpha).graphicsLayer { translationY = 8.dp.toPx() * (1f - seg(t, 50f, 59f)) }) {
                Label("Hearth", size = 32, weight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(2.dp))
            Box(Modifier.alpha(byAlpha)) { Label("by Rob\u2019s Retro Room", size = 12, color = p.sub) }
        }
    }
}
