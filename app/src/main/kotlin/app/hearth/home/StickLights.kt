package app.hearth.home

import android.content.Context
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * The lights around the thumb sticks follow the accent colour. Retroid keeps their colour in an ordinary system setting and its own
 * software passes it on to the lights, so Hearth changes only that setting, never the hardware. Reading it is free, writing needs root.
 * What was there before is remembered and comes back when the switch is turned off. How bright they are stays Retroid's own setting.
 */
class StickLights(private val ctx: Context, private val write: (key: String, value: String?) -> Boolean = Root::setStickLight) {
    private val memory = ctx.getSharedPreferences("stick_lights", Context.MODE_PRIVATE)

    /** The setting's text, or null when the device does not have it. */
    private fun read(key: String): String? = runCatching { android.provider.Settings.System.getString(ctx.contentResolver, key) }.getOrNull()?.trim()?.takeIf { it.isNotEmpty() && it != "null" }

    /** The device has these lights. Some create the colour only when it is chosen for the first time, so the switch counts too. */
    fun found(): Boolean = read(COLOR) != null || read(ENABLED) != null

    /** Gives the sticks this accent colour. Does nothing when they already have it. Lights the player switched off stay off, except right after [fresh]. */
    fun follow(rgb: Int, fresh: Boolean = false): Boolean {
        if (!found()) return false
        val now = read(COLOR)
        // Hearth's own colour is never taken for the player's, also not after Hearth was stopped in between
        if (!memory.contains(BEFORE) || (fresh && now != null && !same(now, memory.getString(LAST, null)))) memory.edit().putString(BEFORE, now.orEmpty()).commit()
        if (fresh) read(ENABLED)?.let { on ->
            if (PAIR.matches(on) && on != "1,1" && write(ENABLED, "1,1")) memory.edit().putString(SWITCH, on).commit()
        }
        val want = pair(rgb)
        if (same(now, want)) return true
        memory.edit().putString(LAST, want).commit()
        return write(COLOR, want)
    }

    /** The player's own colour comes back, and the lights go off again if Hearth had switched them on. What was changed elsewhere meanwhile stays. */
    fun giveBack(): Boolean {
        if (!memory.contains(BEFORE)) return true
        val before = memory.getString(BEFORE, "").orEmpty()
        var ok = true
        if (same(read(COLOR), memory.getString(LAST, null))) ok = write(COLOR, before.takeIf { COLORS.matches(it) })
        memory.getString(SWITCH, null)?.let { if (read(ENABLED) == "1,1") ok = write(ENABLED, it) && ok }
        if (ok) memory.edit().clear().commit()
        return ok
    }

    private fun same(a: String?, b: String?) = a != null && b != null && a.equals(b, ignoreCase = true)

    companion object {
        const val COLOR = "joystick_led_light_picker_color"
        const val ENABLED = "joystick_light_enabled"
        private const val BEFORE = "before"
        private const val LAST = "last"
        private const val SWITCH = "switch"
        /** Left and right stick. */
        val COLORS = Regex("#[0-9a-fA-F]{8}(,#[0-9a-fA-F]{8})?")
        val PAIR = Regex("[01],[01]")

        /**
         * The accent as a light. A screen shows half a value much darker than half as bright, a light does not: without this, orange looks
         * yellow and every colour pale. The strongest part is always full, how bright the lights are is the device's own setting.
         */
        fun led(rgb: Int): Int {
            fun part(shift: Int) = (((rgb shr shift) and 0xFF) / 255.0).pow(2.2)
            val r = part(16); val g = part(8); val b = part(0)
            val top = max(r, max(g, b))
            if (top <= 0.0) return 0
            fun out(v: Double) = (v / top * 255).roundToInt()
            return (out(r) shl 16) or (out(g) shl 8) or out(b)
        }
        fun pair(rgb: Int): String { val one = "#ff%06x".format(java.util.Locale.ROOT, led(rgb)); return "$one,$one" }
    }
}
