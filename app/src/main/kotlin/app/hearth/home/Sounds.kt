package app.hearth.home

import android.content.Context
import android.os.Handler
import android.os.Looper
import app.hearth.home.ui.firelight.FireSound
import app.hearth.home.ui.firelight.FireSounds
import java.io.File

/**
 * When Hearth plays which of the Firelight sounds; the kit's FireSounds makes and plays them (docs/FIRELIGHT.md, "Sounds"). One press gives one
 * sound: while it is dealt with ([tap]) everything asked for is collected, and only what says most is played. A menu entry that starts a game sounds like
 * a start, not like a menu closing. The focus that jumps along when a dialog, a menu or another page appears stays silent.
 */
object Sounds {
    private val main = Handler(Looper.getMainLooper())
    private var asked: ArrayList<FireSound>? = null
    private var quietUntil = 0L
    private var lastEdge = 0L
    private val hint = Runnable { play(FireSound.Select) }

    /** Goes up with everything that was answered, also what stayed silent: a press after which it is the same led nowhere. */
    var count = 0
        private set
    /** A text is being typed in a dialog: there the arrows move the cursor. */
    var typing = false
    /** Only for the tests: what is played. */
    var heard: ((FireSound) -> Unit)? = null

    fun init(context: Context) {
        FireSounds.init(context)
        // the files of the sounds from before Firelight
        val old = listOf("sounds", "sounds2").map { File(context.cacheDir, it) }
        Thread { old.forEach { runCatching { it.deleteRecursively() } } }.start()
    }

    /** What says most wins. Of two that say the same much, the one asked for last. */
    private fun weight(s: FireSound): Int = when (s) {
        FireSound.Move, FireSound.Edge -> 0
        FireSound.Select, FireSound.Back -> 1
        FireSound.Close -> 2
        FireSound.Notify -> 3
        FireSound.Open -> 4
        FireSound.Tab, FireSound.ToggleOn, FireSound.ToggleOff -> 5
        else -> 6
    }

    /** [quiet]: how long the focus stays silent afterwards, in ms. */
    fun play(s: FireSound, quiet: Long = if (weight(s) in 1..2 || weight(s) in 4..5) 250 else 0) {
        if (Looper.myLooper() != Looper.getMainLooper()) { main.post { play(s, quiet) }; return }
        count++
        val now = System.currentTimeMillis()
        quietUntil = maxOf(quietUntil, now + quiet)
        val list = asked
        if (list != null) { list += s; return }
        if (weight(s) > 0) main.removeCallbacks(hint)
        // held at the end of a list or a bar it does not go on and on
        if (s == FireSound.Edge) { val again = now - lastEdge < 200; lastEdge = now; if (again) return }
        heard?.invoke(s)
        FireSounds.play(s)
    }

    /** Runs what a press does and plays one sound for all of it: what it asked for itself, else [or]. */
    fun <T> tap(or: FireSound?, act: () -> T): T {
        val outer = asked
        val mine = ArrayList<FireSound>()
        asked = mine
        try { return act() } finally {
            asked = outer
            var best: FireSound? = null
            for (s in mine) if (best == null || weight(s) >= weight(best)) best = s
            (best?.takeIf { weight(it) > 0 } ?: or ?: best)?.let { play(it) }
        }
    }

    /** An item got the focus. [then] may be more than that (another tab opens) and then sounds like it. */
    fun focus(then: (() -> Unit)?) {
        count++
        if (asked != null) { then?.invoke(); return }
        val silent = System.currentTimeMillis() < quietUntil
        val until = quietUntil
        val mine = ArrayList<FireSound>()
        asked = mine
        try { then?.invoke() } finally { asked = null }
        // moving on may follow at once, so this leaves no silence behind
        quietUntil = until
        if (!silent) play(mine.maxByOrNull { weight(it) } ?: FireSound.Move, 0)
    }

    /** One step of a value or of a row that is a single item: [moved] false at its end. */
    fun step(moved: Boolean) = play(if (moved) FireSound.Move else FireSound.Edge)

    /** A finger on a button hint: what the button does has its own sound, nearly always. When nothing comes, this. */
    fun hintTapped() { main.removeCallbacks(hint); main.postDelayed(hint, 80) }

    /** A press did something that has no sound (a text scrolled). */
    fun silent() { count++ }
}
