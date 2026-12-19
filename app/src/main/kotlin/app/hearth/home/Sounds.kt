package app.hearth.home

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.io.File
import java.io.RandomAccessFile
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin

/**
 * Short interface sounds. They are generated here as tiny tones, so the app ships no audio files, and played through
 * the system's interface-sound volume: silent mode and the volume keys apply as for any other app.
 */
object Sounds {
    @Volatile var enabled = true
    private var pool: SoundPool? = null
    private val ids = HashMap<String, Int>()
    private var last = 0L

    /** 0 = Ember wood (soft knocks with a faint crackle), 1 = Hearth glow (warm rounded tones), 2 = Console (crisp short blips). */
    @Volatile var style = 2

    private const val RATE = 44100
    private fun key(style: Int, name: String) = "$style/$name"

    fun init(ctx: Context) {
        if (pool != null) return
        val sp = SoundPool.Builder()
            .setMaxStreams(3)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .build()
        runCatching {
            val dir = File(ctx.cacheDir, "sounds2").apply { mkdirs() }
            for (st in 0..2) for (name in listOf("move", "select", "back", "crackle", "ignite")) {
                val f = File(dir, "$st-$name.wav")
                write(f, render(st, name))
                ids[key(st, name)] = sp.load(f.path, 1)
            }
        }
        pool = sp
    }

    // ---- synthesis: small building blocks, mixed into one short mono clip ----

    private fun lp(x: FloatArray, fc: Double): FloatArray {
        val a = exp(-2 * PI * fc / RATE).toFloat()
        var s = 0f
        for (i in x.indices) { s = (1 - a) * x[i] + a * s; x[i] = s }
        return x
    }

    private fun norm(x: FloatArray, gain: Double): FloatArray {
        var m = 0f
        for (v in x) m = max(m, abs(v))
        if (m > 0f) for (i in x.indices) x[i] = x[i] / m * gain.toFloat()
        return x
    }

    /** A hollow wood knock: three body modes and a very faint crackle, softened. */
    private fun woodTap(f: Double, ms: Int, gain: Double, crackle: Double, rnd: java.util.Random): FloatArray {
        val n = RATE * ms / 1000
        val x = FloatArray(n)
        val dec = 55.0
        for (i in 0 until n) {
            val t = i.toDouble() / RATE
            var v = sin(2 * PI * f * t) * exp(-t * dec) + 0.45 * sin(2 * PI * f * 2.35 * t) * exp(-t * dec * 1.8) + 0.2 * sin(2 * PI * f * 4.1 * t) * exp(-t * dec * 3)
            v += lp1(rnd.nextDouble() * 2 - 1) * exp(-t * 220) * crackle
            x[i] = v.toFloat()
        }
        val k = (0.003 * RATE).toInt().coerceAtLeast(1)
        for (i in 0 until k.coerceAtMost(n)) x[i] *= i.toFloat() / k
        return norm(lp(x, 2600.0), gain)
    }
    private var crackleState = 0.0
    private fun lp1(v: Double): Double { crackleState = 0.55 * crackleState + 0.45 * v; return crackleState }

    /** A warm rounded tone with a slow, soft start. */
    private fun warm(f: Double, ms: Int, gain: Double, dec: Double = 16.0): FloatArray {
        val n = RATE * ms / 1000
        val x = FloatArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / RATE
            x[i] = ((sin(2 * PI * f * t) + 0.3 * sin(2 * PI * 2 * f * t) + 0.12 * sin(2 * PI * 3 * f * t)) * exp(-t * dec)).toFloat()
        }
        val k = (0.012 * RATE).toInt().coerceAtLeast(1)
        for (i in 0 until k.coerceAtMost(n)) x[i] *= i.toFloat() / k
        return norm(lp(x, 2200.0), gain)
    }

    /** A crisp console-style blip: clean tone with a glassy overtone, a very fast attack and a short decay. */
    private fun blip(f: Double, ms: Int, gain: Double, dec: Double, glideFrom: Double = f): FloatArray {
        val n = RATE * ms / 1000
        val x = FloatArray(n)
        var ph = 0.0
        val glide = (0.012 * RATE).toInt().coerceAtLeast(1)
        for (i in 0 until n) {
            val t = i.toDouble() / RATE
            val fr = if (i < glide) glideFrom + (f - glideFrom) * i / glide else f
            ph += 2 * PI * fr / RATE
            x[i] = ((sin(ph) + 0.22 * sin(2 * ph) + 0.08 * sin(3 * ph)) * exp(-t * dec)).toFloat()
        }
        val k = (0.0015 * RATE).toInt().coerceAtLeast(1)
        for (i in 0 until k.coerceAtMost(n)) x[i] *= i.toFloat() / k
        return norm(lp(x, 7000.0), gain)
    }

    /** A few tiny ember pops. */
    private fun ember(ms: Int, gain: Double, rnd: java.util.Random): FloatArray {
        val n = RATE * ms / 1000
        val x = FloatArray(n)
        repeat(3) {
            val p = rnd.nextInt(n / 2)
            val len = (0.004 * RATE).toInt()
            for (i in 0 until len) if (p + i < n) x[p + i] += ((rnd.nextDouble() * 2 - 1) * exp(-i / (len / 4.0))).toFloat()
        }
        return norm(lp(x, 3000.0), gain)
    }

    private fun mix(a: FloatArray, b: FloatArray, offsetMs: Int): FloatArray {
        val off = RATE * offsetMs / 1000
        val o = FloatArray(max(a.size, off + b.size))
        for (i in a.indices) o[i] += a[i]
        for (i in b.indices) o[off + i] += b[i]
        return o
    }

    private fun render(style: Int, name: String): FloatArray {
        val rnd = java.util.Random(5)
        // the setup splash: embers crackle as the fire is lit, then a warm tone opens up with the flame (same in both styles)
        if (name == "crackle") return ember(380, 0.34, rnd)
        if (name == "ignite") return mix(mix(warm(262.0, 900, 0.30, 3.2), warm(392.0, 1100, 0.24, 2.6), 260), ember(500, 0.16, rnd), 60)
        if (style == 2) return when (name) {
            "move" -> blip(1500.0, 38, 0.20, 85.0, glideFrom = 1900.0)
            "select" -> mix(blip(880.0, 90, 0.30, 30.0), blip(1319.0, 170, 0.28, 17.0), 60)
            else -> mix(blip(988.0, 80, 0.28, 32.0), blip(659.0, 150, 0.28, 20.0), 55)
        }
        return if (style == 0) when (name) {
            "move" -> woodTap(330.0, 60, 0.22, 0.15, rnd)
            "select" -> mix(woodTap(294.0, 110, 0.34, 0.25, rnd), woodTap(440.0, 150, 0.28, 0.10, rnd), 65)
            else -> mix(woodTap(370.0, 100, 0.30, 0.20, rnd), woodTap(247.0, 140, 0.30, 0.15, rnd), 65)
        } else when (name) {
            "move" -> warm(330.0, 70, 0.20, 30.0)
            "select" -> mix(mix(warm(330.0, 170, 0.32), warm(494.0, 230, 0.26), 60), ember(120, 0.12, rnd), 20)
            else -> mix(warm(392.0, 140, 0.28), warm(262.0, 220, 0.28), 55)
        }
    }

    private fun write(f: File, samples: FloatArray) {
        val pcm = ByteArray(samples.size * 2)
        for (i in samples.indices) {
            val v = (samples[i] * 32767).toInt().coerceIn(-32768, 32767)
            pcm[2 * i] = (v and 0xFF).toByte(); pcm[2 * i + 1] = ((v shr 8) and 0xFF).toByte()
        }
        RandomAccessFile(f, "rw").use { w ->
            w.setLength(0)
            fun le(x: Int) = byteArrayOf(x.toByte(), (x shr 8).toByte(), (x shr 16).toByte(), (x shr 24).toByte())
            w.writeBytes("RIFF"); w.write(le(36 + pcm.size)); w.writeBytes("WAVEfmt "); w.write(le(16))
            w.write(byteArrayOf(1, 0, 1, 0)); w.write(le(RATE)); w.write(le(RATE * 2)); w.write(byteArrayOf(2, 0, 16, 0))
            w.writeBytes("data"); w.write(le(pcm.size)); w.write(pcm)
        }
    }

    private fun play(name: String, minGapMs: Long) {
        if (!enabled) return
        val now = System.currentTimeMillis()
        if (now - last < minGapMs) return
        last = now
        val id = ids[key(style, name)] ?: return
        pool?.play(id, 1f, 1f, 1, 0, 1f)
    }

    /** Focus moved to another item. */
    fun move() = play("move", 60)
    /** An item was activated. */
    fun select() = play("select", 80)
    /** One step back. */
    fun back() = play("back", 80)
    /** The setup splash: a stone is set, the embers crackle, the flame opens. */
    fun stone() = play("move", 0)
    fun crackle() = play("crackle", 0)
    fun ignite() = play("ignite", 0)
}
