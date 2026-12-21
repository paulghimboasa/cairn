@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package app.hearth.home.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.home.AppData
import app.hearth.home.LongPress
import app.hearth.home.ThemeMode

class Pal(
    val bg: Color, val surface: Color, val surface2: Color,
    val text: Color, val sub: Color, val line: Color,
    val accent: Color, val onAccent: Color, val dark: Boolean,
    /** The one fill and edge of every secondary button, so circles, pills and hint keys all match. */
    val btn: Color, val btnEdge: Color,
    /** Panels that must never be see-through: dialogs and tour cards. Firelight only; elsewhere the surface. */
    val solid: Color = surface,
    /** The Firelight palette this one was made from, in the Firelight alpha; null in the normal Hearth. */
    val fire: app.hearth.home.ui.firelight.FirePal? = null,
)

/** True in the Firelight alpha (built with -Pfirelight=true). */
val FIRELIGHT: Boolean = app.hearth.home.BuildConfig.FIRELIGHT

/** Hearth's palette in Firelight's colours: warm, glass over the app's own screens, solid dialogs. */
private fun firePalette(mode: ThemeMode, base: Color): Pal {
    val f = app.hearth.home.ui.firelight.firePal(
        when (mode) { ThemeMode.LIGHT -> app.hearth.home.ui.firelight.FireMode.Light; ThemeMode.AMOLED -> app.hearth.home.ui.firelight.FireMode.Amoled; else -> app.hearth.home.ui.firelight.FireMode.Dark },
        if (mode == ThemeMode.LIGHT) androidx.compose.ui.graphics.lerp(base, Color.Black, 0.22f) else base,
    )
    val raised = when (f.mode) {
        app.hearth.home.ui.firelight.FireMode.Light -> Color(0xFFE8DCCF)
        app.hearth.home.ui.firelight.FireMode.Amoled -> Color(0xFF1E1410)
        else -> Color(0xFF3A2418)
    }
    return Pal(f.bg, f.glass, raised, f.text, f.sub, f.line, f.accent, f.onAccent, f.isDark, f.glass, f.line, solid = f.solid, fire = f)
}

/**
 * The palette inside a focused item in the Firelight alpha: its text turns dark on the cream fill (light on the dark fill
 * of the Light theme). FocusBox hands it to its content, so whatever reads LocalPal there stays readable.
 */
fun Pal.onFocus(): Pal {
    val f = fire ?: return this
    return Pal(bg, surface, surface2, f.onFocus, f.onFocusSub, line, f.onFocusAccent, onAccent, f.mode == app.hearth.home.ui.firelight.FireMode.Light, btn, btnEdge, solid, f)
}

val accentNames = listOf("Amber", "Mint", "Blue", "Violet", "Pink", "Red", "Orange", "Yellow", "Lime", "Cyan", "Grey")
val accentColors = listOf(
    Color(0xFFFFB454), Color(0xFF7CE0C3), Color(0xFF6AA9FF), Color(0xFFA58BFF), Color(0xFFFF7EB6), Color(0xFFFF6B6B),
    Color(0xFFFFA24D), Color(0xFFF2D14B), Color(0xFFA6E05A), Color(0xFF4DD6E8), Color(0xFFC8CDD6),
)

fun palette(mode: ThemeMode, accent: Int, systemDark: Boolean): Pal {
    val m = if (mode == ThemeMode.SYSTEM) (if (systemDark) ThemeMode.DARK else ThemeMode.LIGHT) else mode
    val base = accentColors[accent.coerceIn(0, accentColors.size - 1)]
    if (FIRELIGHT) return firePalette(m, base)
    return when (m) {
        ThemeMode.LIGHT -> {
            val a = androidx.compose.ui.graphics.lerp(base, Color.Black, 0.22f)
            Pal(Color(0xFFF4F1EA), Color(0xFFFFFFFF), Color(0xFFDDD8CB), Color(0xFF1B1C1F), Color(0xFF4B4E55), Color(0x22000000), a, Color(0xFF1B1409), false, Color(0xFFDDD8CB), Color(0x00000000))
        }
        ThemeMode.AMOLED -> Pal(Color(0xFF000000), Color(0xFF0B0C0E), Color(0xFF16181C), Color(0xFFF2F3F5), Color(0xFF8D919A), Color(0x22FFFFFF), base, Color(0xFF101114), true, Color(0xFF16181C), Color(0x00FFFFFF))
        else -> Pal(Color(0xFF14161B), Color(0xFF1D2026), Color(0xFF2A2E36), Color(0xFFF2F3F5), Color(0xFF9AA0AA), Color(0x22FFFFFF), base, Color(0xFF101114), true, Color(0xFF2A2E36), Color(0x00FFFFFF))
    }
}

val LocalPal = staticCompositionLocalOf { palette(ThemeMode.DARK, 0, true) }
val LocalAnim = staticCompositionLocalOf { true }

/** True on narrow screens (a phone held upright). Layouts stack instead of sitting side by side. */
val LocalCompact = staticCompositionLocalOf { false }
/** True when the screen is clearly taller than wide (a phone held upright). Layouts made for that shape use this; [LocalCompact] decides the width-driven ones. */
val LocalUpright = staticCompositionLocalOf { false }
@Composable
fun upright(): Boolean = LocalUpright.current

/** Screen shapes that Settings can simulate on any device: name and size in layout units. Index 0 is the real screen. */
object SimScreens {
    val names = listOf("Real screen", "16:9 handheld, 830 x 467", "4:3 handheld, 623 x 467", "Retroid Classic, 536 x 467", "Phone upright, 467 x 1012")
    private val sizes = listOf<Pair<Float, Float>?>(null, 830f to 467f, 623f to 467f, 536f to 467f, 467f to 1012f)
    fun units(i: Int): Pair<Float, Float>? = sizes.getOrNull(i)
}

/** About how wide one hint is in layout units: the key badge plus its word. */
private fun hintWidth(key: String, label: String): Float = (if (key.length > 2) 66f else 50f) + label.removePrefix("~").length * 7.5f + 12f

/** Drops the least needed hints until the rest fit in [room] units. A and Start stay; Select, L1, R1, B, Y and X go first, in that order. */
fun fitHints(hints: List<Pair<String, String>>, room: Float): List<Pair<String, String>> {
    var list = hints
    for (k in listOf("Select", "L1", "R1", "B", "Y", "X")) {
        if (list.sumOf { hintWidth(it.first, it.second).toDouble() } <= room) break
        list = list.filter { it.first != k }
    }
    return list
}

/** "Darken light icons": set from the settings in AppRoot. */
val LocalDarkenIcons = staticCompositionLocalOf { true }
/** Marks a button that the tour can ring, for parts that do not know the view model (the hints and the search button). */
val LocalTourMark = staticCompositionLocalOf<(String) -> Modifier> { { Modifier } }
/** True when a controller is in use (a gamepad is connected, or a gamepad key was pressed). Decides hints and wording, not the layout. */
val LocalController = staticCompositionLocalOf { false }
/** The window size in layout units. */
val LocalScreenSize = staticCompositionLocalOf { androidx.compose.ui.unit.DpSize(640.dp, 467.dp) }
/** A list height in a dialog: the wanted one, but never more than fits above and below the title and buttons. */
@Composable
fun dlgMax(wanted: androidx.compose.ui.unit.Dp): androidx.compose.ui.unit.Dp = minOf(wanted, LocalScreenSize.current.height - 170.dp)

/** Lets any screen show an on-screen back button for touch use. Null when there is nothing to go back to. */
val LocalBack = staticCompositionLocalOf<(() -> Unit)?> { null }

@Composable
fun HearthTheme(data: AppData, content: @Composable () -> Unit) {
    val sysDark = isSystemInDarkTheme()
    val pal = palette(data.settings.theme, data.settings.accent, sysDark)
    CompositionLocalProvider(LocalPal provides pal, LocalAnim provides data.settings.animations, app.hearth.home.ui.firelight.LocalFireSerif provides app.hearth.home.ui.firelight.hearth.HearthFraunces) { content() }
}

@Composable
fun Label(
    text: String, modifier: Modifier = Modifier, size: Int = 16, color: Color? = null,
    weight: FontWeight = FontWeight.Normal, maxLines: Int = 1,
) {
    // Firelight: big titles in the serif
    val serif = LocalPal.current.fire != null && size >= 22 && weight >= FontWeight.SemiBold
    Text(
        text, modifier = modifier, color = color ?: LocalPal.current.text, fontSize = size.sp, fontWeight = weight,
        maxLines = maxLines, overflow = TextOverflow.Ellipsis,
        fontFamily = if (serif) app.hearth.home.ui.firelight.LocalFireSerif.current else null,
    )
}

@Composable
fun SubLabel(text: String, modifier: Modifier = Modifier, size: Int = 14, maxLines: Int = 2) =
    Label(text, modifier, size, LocalPal.current.sub, maxLines = maxLines)

/** A soft drop shadow that follows [shape]. Dark themes get a stronger one, because black on near-black is hard to see. */
@Composable
fun Modifier.lift(elevation: Dp, shape: Shape, tint: Color = Color.Black): Modifier {
    if (elevation <= 0.dp) return this
    // Firelight: glass shows a shadow under it as a dark smudge, so only the focus glow (an accent shadow) is drawn
    if (LocalPal.current.fire != null && tint == Color.Black) return this
    val e = if (LocalPal.current.dark) elevation * 1.6f else elevation
    return this.shadow(e, shape, clip = false, ambientColor = tint, spotColor = tint)
}

/** The focus target that was focused last, so closing a dialog can hand the focus back to the row that opened it. */
object LastFocus {
    @Volatile var current: androidx.compose.ui.focus.FocusRequester? = null
}

/** The one building block for everything that can be focused with a controller. */
@Composable
fun FocusBox(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
    selected: Boolean = false,
    background: Color? = null,
    onFocus: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    elevate: Boolean = true,
    /** A thin edge while not focused (buttons). */
    edge: Color? = null,
    /** Takes focus and clicks but draws nothing: the content shows its own focus. */
    plain: Boolean = false,
    /** Where content shorter than the box sits. Rows with a minimum height pass CenterStart, so their text is centred vertically. */
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val p = LocalPal.current
    val anim = LocalAnim.current
    var focused by remember { mutableStateOf(false) }
    val own = remember { androidx.compose.ui.focus.FocusRequester() }
    val scale by animateFloatAsState(if (focused && anim && !plain) 1.03f else 1f, tween(120), label = "focusScale")
    // an accent-filled item keeps its fill when focused, so its dark text stays readable; the white ring shows the focus
    val keepFill = background == p.accent || background == Color(0xFFD93B3B)
    val rest = background ?: if (selected) p.accent.copy(alpha = 0.16f) else Color.Transparent
    // buttons and tiles with a fill rest on a small shadow; whatever has focus lifts higher
    val raised = elevate && background != null && background != Color.Transparent
    val lifted by animateDpAsState(if (!elevate || plain) 0.dp else if (focused) 4.dp else if (raised) 3.dp else 0.dp, tween(if (anim) 120 else 0), label = "focusLift")
    // without a fill of its own the item loses its focus fill at once, so its shadow has to go at once too:
    // fading out, it showed through as a grey box behind the item
    val elev = if (!focused && !raised) 0.dp else lifted
    // the held A button runs the long-press action of the item that has focus
    androidx.compose.runtime.SideEffect { if (focused) LongPress.current = onLongClick }
    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .lift(elev, shape, if (focused && elevate) p.accent.copy(alpha = 0.45f) else Color.Black)
            .clip(shape)
            .background(if (plain) Color.Transparent else if (focused && !keepFill) (p.fire?.focusFill ?: p.surface2) else rest, shape)
            .then(
                if (plain) Modifier
                // Firelight: the cream fill, a thin ring and the glow (the accent shadow of lift)
                else if (focused && p.fire != null) Modifier.border(if (keepFill) 2.dp else 1.dp, if (keepFill) p.fire.focusFill else p.fire.ring, shape)
                else if (focused) Modifier.border(2.dp, if (keepFill) p.text else p.accent, shape)
                else if (edge != null) Modifier.border(1.dp, edge, shape) else Modifier,
            )
            .focusRequester(own)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) { LastFocus.current = own; LongPress.current = onLongClick; app.hearth.home.Sounds.move(); onFocus?.invoke() } else if (LongPress.current === onLongClick) LongPress.current = null
            }
            // no indication: FocusBox draws its own focus, and the default one laid a dark rectangle over the whole focused row
            .combinedClickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null, onClick = { app.hearth.home.Sounds.select(); onClick() }, onLongClick = onLongClick),
        contentAlignment = contentAlignment,
    ) {
        // Firelight: on the cream fill the content reads a dark palette
        if (focused && !plain && !keepFill && p.fire != null) CompositionLocalProvider(LocalPal provides p.onFocus()) { content() } else content()
    }
}

enum class BtnKind { Normal, Primary, Danger }

/**
 * The one button of the app. Always a full pill: with only an icon it has equal width and height, so it is a circle.
 * Secondary buttons all share [Pal.btn]; primary uses the accent, danger a red tint.
 */
@Composable
fun HButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: List<String>? = null,
    label: String? = null,
    kind: BtnKind = BtnKind.Normal,
    size: Dp = 40.dp,
    selected: Boolean = false,
    /** Icon above a small label, for the narrow bottom bar. */
    stacked: Boolean = false,
    glyph: String? = null,
    /** Fills the icon (the favorite star when it is on). */
    iconFilled: Boolean = false,
    /** Colour of the icon, when it should not follow the button text (the favorite star). */
    iconColor: Color? = null,
    onFocus: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    val p = LocalPal.current
    val fill = when (kind) {
        BtnKind.Primary -> p.accent
        BtnKind.Danger -> Color(0xFFD93B3B)
        else -> if (selected) p.surface2 else p.btn
    }
    val fg = when (kind) {
        BtnKind.Primary -> p.onAccent
        BtnKind.Danger -> Color.White
        else -> p.text
    }
    val iconOnly = label == null && !stacked
    val sizeMod = if (iconOnly) Modifier.size(size) else Modifier.heightIn(min = size)
    FocusBox(
        if (enabled) onClick else ({}), modifier.then(sizeMod).then(if (enabled) Modifier else Modifier.alpha(0.4f)), RoundedCornerShape(50), background = fill, onFocus = onFocus, onLongClick = onLongClick,
        edge = null,
    ) {
        val fg = if (kind == BtnKind.Normal) LocalPal.current.text else fg
        if (stacked) {
            Column(Modifier.align(Alignment.Center).padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                if (icon != null) SvgIcon(icon, color = fg)
                if (label != null) Label(label, size = 12, color = LocalPal.current.sub)
            }
        } else {
            Row(
                Modifier.align(Alignment.Center).padding(horizontal = if (iconOnly) 0.dp else 18.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (icon != null) SvgIcon(icon, color = iconColor ?: fg, filled = iconFilled)
                if (glyph != null) Label(glyph, size = 20, color = fg)
                if (label != null) Label(label, size = 15, color = fg, weight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun CButton(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    primary: Boolean = false, danger: Boolean = false,
) = HButton(onClick, modifier, label = text, kind = if (primary) BtnKind.Primary else if (danger) BtnKind.Danger else BtnKind.Normal)

@Composable
fun SettingRow(
    title: String, sub: String? = null, value: String? = null, modifier: Modifier = Modifier,
    onFocus: (() -> Unit)? = null, icon: List<String>? = null, onClick: () -> Unit,
) {
    FocusBox(onClick, modifier.fillMaxWidth().heightIn(min = 52.dp), onFocus = onFocus, contentAlignment = Alignment.CenterStart) {
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
            // a longer value gets its own line under the title when the row itself is narrow, so the title keeps its room
            val stack = value != null && value.length > 9 && maxWidth < ScaleSpec.STACK_ROW_BELOW.dp
            if (stack) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (icon != null) { SvgIcon(icon, size = 22.dp, color = LocalPal.current.accent); Spacer(Modifier.width(14.dp)) }
                        Column(Modifier.weight(1f)) {
                            Label(title, size = 17)
                            if (sub != null) SubLabel(sub)
                        }
                    }
                    Label(value!!, Modifier.padding(top = 4.dp, start = if (icon != null) 36.dp else 0.dp), 16, LocalPal.current.accent, maxLines = 2)
                }
            } else {
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (icon != null) { SvgIcon(icon, size = 22.dp, color = LocalPal.current.accent); Spacer(Modifier.width(14.dp)) }
                    Column(Modifier.weight(1f)) {
                        Label(title, size = 17)
                        if (sub != null) SubLabel(sub)
                    }
                    if (value != null) {
                        Spacer(Modifier.width(12.dp))
                        Label(value, size = 16, color = LocalPal.current.accent, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun ToggleRow(title: String, sub: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPal.current
    FocusBox({ onChange(!checked) }, Modifier.fillMaxWidth().heightIn(min = 52.dp), contentAlignment = Alignment.CenterStart) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Label(title, size = 17)
                if (sub != null) SubLabel(sub)
            }
            Spacer(Modifier.width(12.dp))
            Box(
                Modifier.size(width = 44.dp, height = 24.dp).clip(RoundedCornerShape(50))
                    .background(if (checked) p.accent else p.line),
                contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
            ) {
                Box(Modifier.padding(3.dp).size(18.dp).clip(CircleShape).background(if (checked) p.onAccent else p.sub))
            }
        }
    }
}

@Composable
fun SectionTitle(text: String) {
    Label(text.uppercase(), Modifier.padding(start = 14.dp, top = 14.dp, bottom = 4.dp), 12, LocalPal.current.sub, FontWeight.SemiBold)
}

/** Cycles through options, so one row replaces a whole group of radio buttons. */
@Composable
fun ChoiceRow(title: String, sub: String? = null, options: List<String>, index: Int, onChange: (Int) -> Unit) {
    SettingRow(title, sub, options.getOrElse(index) { "" }) { onChange((index + 1) % options.size) }
}

/** A row that opens a list to pick from, like a drop-down. A opens it, A on an entry picks it. */
@Composable
fun DropRow(
    vm: app.hearth.home.AppViewModel, title: String, sub: String? = null, options: List<String>, index: Int,
    modifier: Modifier = Modifier, onChange: (Int) -> Unit,
) {
    SettingRow(title, sub, options.getOrElse(index) { "" }, modifier) {
        vm.dialog = app.hearth.home.Dlg.Pick(title, options, index, null, onChange)
    }
}

@Composable
fun Segmented(
    options: List<String>, index: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier,
    focus: androidx.compose.ui.focus.FocusRequester? = null,
) {
    val p = LocalPal.current
    Row(modifier.lift(2.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(p.surface).horizontalScroll(rememberScrollState()).padding(3.dp)) {
        options.forEachIndexed { i, o ->
            val m = if (i == index && focus != null) Modifier.focusRequester(focus) else Modifier
            FocusBox({ onChange(i) }, m.heightIn(min = 40.dp), RoundedCornerShape(50), background = if (i == index) p.accent else Color.Transparent, elevate = false) {
                Label(o, Modifier.padding(horizontal = 16.dp, vertical = 9.dp).align(Alignment.Center), 15, if (i == index) p.onAccent else p.text)
            }
        }
    }
}

@Composable
fun Pill(text: String, ok: Boolean? = null) {
    val p = LocalPal.current
    val c = when (ok) { true -> Color(0xFF6FD08C); false -> Color(0xFFFFB454); null -> p.sub }
    Box(Modifier.clip(RoundedCornerShape(50)).background(c.copy(alpha = 0.16f)).padding(horizontal = 10.dp, vertical = 3.dp)) {
        Label(text, size = 13, color = c)
    }
}

/** Hint keys that a finger can press too: they send the same event as the controller button. */
private fun padFor(key: String): app.hearth.home.Pad? = when (key) {
    "X" -> app.hearth.home.Pad.X
    "Y" -> app.hearth.home.Pad.Y
    "L1" -> app.hearth.home.Pad.L1
    "R1" -> app.hearth.home.Pad.R1
    "Start" -> app.hearth.home.Pad.START
    "Select" -> app.hearth.home.Pad.SELECT
    else -> null
}

@Composable
internal fun HintKey(key: String, inert: Boolean) {
    val p = LocalPal.current
    val back = LocalBack.current
    val pad = padFor(key)
    val act: (() -> Unit)? = when {
        inert -> null
        pad != null -> ({ app.hearth.home.InputBus.events.tryEmit(pad); Unit })
        key == "B" -> back
        else -> null
    }
    val shape = RoundedCornerShape(50)
    val size = Modifier.heightIn(min = 40.dp).widthIn(min = 40.dp)
    if (act != null) {
        // focusable, so the accent outline shows when the D-pad reaches it
        FocusBox(act, size, shape, background = p.fire?.hintKey ?: p.btn) {
            HintGlyph(key, Modifier.align(Alignment.Center).padding(horizontal = 8.dp), if (p.fire != null) p.fire.onHintKey else p.text)
        }
    } else {
        Box(size.lift(3.dp, shape).clip(shape).background(p.fire?.hintKey ?: p.btn).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
            HintGlyph(key, Modifier, if (p.fire != null) p.fire.onHintKey else p.text)
        }
    }
}

@Composable
private fun HintGlyph(key: String, modifier: Modifier, color: Color) {
    androidx.compose.material3.Text(
        key, modifier, color = color, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
        style = androidx.compose.ui.text.TextStyle(
            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
            lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
                androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center, androidx.compose.ui.text.style.LineHeightStyle.Trim.Both),
        ),
    )
}

@Composable
fun HintBar(hints: List<Pair<String, String>>, inert: Set<String> = emptySet()) {
    val p = LocalPal.current
    val compact = LocalCompact.current
    if (compact && !LocalController.current) return  // a phone held upright is used by touch: the hint keys would only take space
    val side = if (compact) 16.dp else 28.dp
    val room = LocalScreenSize.current.width.value - 2 * side.value
    Row(Modifier.fillMaxWidth().fireBar().height(56.dp).padding(horizontal = side), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
        HintItems(fitHints(hints, room), inert)
    }
}

@Composable
fun HintItems(hints: List<Pair<String, String>>, inert: Set<String> = emptySet()) {
    val p = LocalPal.current
    hints.forEach { (k, v) ->
        // one row per hint, centred, so the badge and its word share one centre line. The space to the next hint is outside the tour's ring
        Row(Modifier.padding(end = if (v.isEmpty()) 10.dp else 12.dp).then(LocalTourMark.current("hint-$k")), verticalAlignment = Alignment.CenterVertically) {
            k.split("/").forEachIndexed { n, part ->
                if (n > 0) Spacer(Modifier.width(4.dp))
                HintKey(part, part in inert)
            }
            // a label starting with ~ is shown struck through
            if (v.isNotEmpty()) androidx.compose.material3.Text(
                v.removePrefix("~"), Modifier.padding(start = 6.dp), color = p.sub, fontSize = 14.sp, maxLines = 1,
                textDecoration = if (v.startsWith("~")) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
                style = androidx.compose.ui.text.TextStyle(
                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
                        androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center, androidx.compose.ui.text.style.LineHeightStyle.Trim.Both),
                ),
            )
        }
    }
}

/** Standard screen: title row (with a back button for touch), content, hint bar. */
@Composable
fun Frame(
    title: String, hints: List<Pair<String, String>>, trailing: @Composable () -> Unit = {},
    inert: Set<String> = emptySet(),
    /** Replaces the plain title, for example with platform tabs. */
    headerCenter: (@Composable () -> Unit)? = null,
    /** Shows the clock and battery at the top right. */
    status: Boolean = false,
    /** False when [trailing] is empty, so a narrow screen does not reserve a blank row. */
    hasTrailing: Boolean = true,
    /** Replaces the hint bar at the bottom. */
    bar: (@Composable () -> Unit)? = null,
    /** A search button left of the clock, on wide screens. On a narrow screen search sits in the bottom bar. */
    onSearch: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val back = LocalBack.current
    val p = LocalPal.current
    val compact = LocalCompact.current
    val side = if (compact) 16.dp else 28.dp
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = side), verticalAlignment = Alignment.CenterVertically) {
            if (back != null) {
                HButton(back, icon = Icons.back)
                Spacer(Modifier.width(12.dp))
            }
            if (headerCenter != null) Box(Modifier.weight(1f)) { headerCenter() }
            else Label(title, Modifier.weight(1f), 26, weight = FontWeight.SemiBold)
            if (!compact) { trailing() }
            if (!compact && onSearch != null) {
                if (status) Spacer(Modifier.width(12.dp))
                HButton(onSearch, LocalTourMark.current("search"), icon = Icons.search)
            }
            if (status && (!upright() || headerCenter == null)) {
                if (!upright()) Spacer(Modifier.width(16.dp))
                StatusBar()
            }
        }
        if (compact && hasTrailing) {
            // the actions go on their own row that scrolls sideways, so nothing is cut off
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = side, end = side, top = 4.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                trailing()
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) { content() }
        if (bar != null) bar() else HintBar(hints, inert)
    }
}

/** Side margin of a screen: tighter on a narrow phone. */
@Composable
fun sidePad(): androidx.compose.ui.unit.Dp = if (LocalCompact.current) 16.dp else 28.dp

/** The one colour of a favorite star everywhere: warm yellow on dark themes, a deeper amber on the light one. */
@Composable
fun favColor(): Color = if (LocalPal.current.dark) Color(0xFFF2D14B) else Color(0xFFD99A00)

/** The star that marks a favorite on covers and in lists: the same shape as the star on the favorite button. */
@Composable
fun FavStar(modifier: Modifier = Modifier, size: Dp = 18.dp) {
    SvgIcon(Icons.star, modifier, size, favColor(), stroke = 1.2f, filled = true)
}

/** Firelight: the hint bar sits on a dark warm band with a thin warm line on top. Nothing in the normal Hearth. */
@Composable
fun Modifier.fireBar(): Modifier {
    val f = LocalPal.current.fire ?: return this
    val band = if (f.isDark) Color(0x8C140804) else Color(0x66FFFFFF)
    return this.background(band).drawBehind { drawRect(f.line, size = androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx())) }
}

/** Firelight: the warm light rising from the bottom of the screen. Nothing in the normal Hearth. */
@Composable
fun FireWarmth() {
    val f = LocalPal.current.fire ?: return
    if (f.warmth <= 0f) return
    Box(
        Modifier.fillMaxSize().drawBehind {
            drawRect(
                androidx.compose.ui.graphics.Brush.radialGradient(
                    0f to Color(0xFFE0702E).copy(alpha = f.warmth),
                    0.6f to Color(0xFF8A3A1A).copy(alpha = f.warmth / 3f),
                    1f to Color.Transparent,
                    center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height * 1.1f),
                    radius = maxOf(size.width, size.height) * 0.95f,
                ),
            )
        },
    )
}
