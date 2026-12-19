package app.hearth.home.ui

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp

/** 0 Flat (outline on focus), 1 Soft lift (raised surfaces, no outline). */
val LocalLook = staticCompositionLocalOf { 0 }

/** The colour of the surface the buttons sit on, so a raised button looks pushed out of it. Null: the page colour. */
val LocalSurfaceBase = staticCompositionLocalOf<Color?> { null }

/** The two shadow colours of a raised or sunken shape on [base]: one dark (bottom right), one light (top left). */
internal fun neoDarkOf(base: Color, dark: Boolean): Color =
    androidx.compose.ui.graphics.lerp(base, Color.Black, if (dark) 0.55f else 0.17f)

internal fun neoLightOf(base: Color, dark: Boolean): Color =
    androidx.compose.ui.graphics.lerp(base, Color.White, if (dark) 0.07f else 0.9f)

private fun DrawScope.corner(shape: Shape): Float {
    val r = (shape as? CornerBasedShape)?.topStart?.toPx(Size(size.width, size.height), this) ?: 0f
    return r.coerceAtMost(minOf(size.width, size.height) / 2f)
}

private fun paintOf(fill: Color, blur: Float, dx: Float, dy: Float, shadow: Color) =
    android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = fill.toArgb()
        setShadowLayer(blur, dx, dy, shadow.toArgb())
    }

/** A shape pushed out of its surface: a dark shadow down and to the right, a light one up and to the left. Drawn outside the shape. */
fun Modifier.neoRaised(shape: Shape, fill: Color, dark: Color, light: Color, blur: Dp, offset: Dp): Modifier = drawBehind {
    val r = corner(shape)
    val b = blur.toPx(); val o = offset.toPx()
    val c = drawContext.canvas.nativeCanvas
    c.drawRoundRect(0f, 0f, size.width, size.height, r, r, paintOf(fill, b, o, o, dark))
    c.drawRoundRect(0f, 0f, size.width, size.height, r, r, paintOf(fill, b, -o, -o, light))
}

/** A shape pressed into its surface: the shadows fall inside. Must be drawn after the shape was clipped and filled. */
fun Modifier.neoInset(shape: Shape, fill: Color, dark: Color, light: Color, blur: Dp, offset: Dp): Modifier = drawBehind {
    val r = corner(shape)
    val b = blur.toPx(); val o = offset.toPx()
    val big = b + o + 16f
    val path = android.graphics.Path().apply {
        fillType = android.graphics.Path.FillType.EVEN_ODD
        addRect(-big, -big, size.width + big, size.height + big, android.graphics.Path.Direction.CW)
        addRoundRect(0f, 0f, size.width, size.height, r, r, android.graphics.Path.Direction.CW)
    }
    val c = drawContext.canvas.nativeCanvas
    c.drawPath(path, paintOf(fill, b, o, o, dark))
    c.drawPath(path, paintOf(fill, b, -o, -o, light))
}
