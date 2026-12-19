package app.hearth.home

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.io.File
import java.io.RandomAccessFile
import kotlin.math.PI
import kotlin.math.exp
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

    fun init(ctx: Context) {
        if (pool != null) return
        val sp = SoundPool.Builder()
            .setMaxStreams(3)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .build()
        runCatching {
            val dir = File(ctx.cacheDir, "sounds").apply { mkdirs() }
            // name, pitch in Hz, length in ms, loudness
            listOf(Tone("move", 880.0, 28, 0.20), Tone("select", 1175.0, 70, 0.30), Tone("back", 660.0, 60, 0.26)).forEach { t ->
                val f = File(dir, t.name + ".wav")
                write(f, t)
                ids[t.name] = sp.load(f.path, 1)
            }
        }
        pool = sp
    }

    private class Tone(val name: String, val hz: Double, val ms: Int, val gain: Double)

    private fun write(f: File, t: Tone) {
        val rate = 22050
        val n = rate * t.ms / 1000
        val pcm = ByteArray(n * 2)
        for (i in 0 until n) {
            val env = exp(-5.0 * i / n) * (if (i < 80) i / 80.0 else 1.0)
            val v = (sin(2 * PI * t.hz * i / rate) * env * t.gain * 32767).toInt().coerceIn(-32768, 32767)
            pcm[2 * i] = (v and 0xFF).toByte(); pcm[2 * i + 1] = ((v shr 8) and 0xFF).toByte()
        }
        RandomAccessFile(f, "rw").use { w ->
            w.setLength(0)
            fun le(x: Int) = byteArrayOf(x.toByte(), (x shr 8).toByte(), (x shr 16).toByte(), (x shr 24).toByte())
            w.writeBytes("RIFF"); w.write(le(36 + pcm.size)); w.writeBytes("WAVEfmt "); w.write(le(16))
            w.write(byteArrayOf(1, 0, 1, 0)); w.write(le(rate)); w.write(le(rate * 2)); w.write(byteArrayOf(2, 0, 16, 0))
            w.writeBytes("data"); w.write(le(pcm.size)); w.write(pcm)
        }
    }

    private fun play(name: String, minGapMs: Long) {
        if (!enabled) return
        val now = System.currentTimeMillis()
        if (now - last < minGapMs) return
        last = now
        val id = ids[name] ?: return
        pool?.play(id, 1f, 1f, 1, 0, 1f)
    }

    /** Focus moved to another item. */
    fun move() = play("move", 60)
    /** An item was activated. */
    fun select() = play("select", 80)
    /** One step back. */
    fun back() = play("back", 80)
}
