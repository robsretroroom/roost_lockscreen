package app.hearth.roost.ui.roost

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import app.hearth.roost.firelight.FireSounds
import app.hearth.roost.firelight.FireSplashSpec
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

// moves to kit 38

/**
 * The splash's sound: three wooden notes that rise, D, A and D, as the rooster wakes. The voice is the kit's marimba (FireSounds.kt: its note, its room and its
 * low passes, with the same numbers). [LEVEL] is measured, so it is as loud as the kit's other splashes.
 */
object RoostSplashSound {
    const val RATE = 44100; const val VERSION = 1; const val LEVEL = 0.38
    private class Note(val at: Float, val hz: Double, val ms: Int, val gain: Double, val decay: Double)
    /** When, in percent of the splash: the eye begins to open, is half open, and the rooster crows. */
    private val notes = listOf(Note(38f, 293.66, 700, 0.75, 6.0), Note(43.5f, 440.0, 900, 0.8, 5.0), Note(49f, 587.33, 2200, 0.9, 2.2), Note(49f, 293.66, 2200, 0.35, 2.0))

    fun render(): FloatArray {
        fun at(p: Float) = (p * FireSplashSpec.TOTAL_MS / 100).toInt() * RATE / 1000
        val dry = DoubleArray(notes.maxOf { at(it.at) + it.ms * RATE / 1000 } + RATE / 5)
        for (n in notes) { val x = note(n); val s = at(n.at); for (i in x.indices) dry[s + i] += x[i] }
        val wet = dry.copyOf(); for ((d, g) in listOf(0.023 to 0.072, 0.041 to 0.048, 0.067 to 0.03)) { val k = (d * RATE).toInt(); val echo = wet.copyOfRange(0, wet.size - k); lowPass(echo, 1400.0); for (i in echo.indices) wet[i + k] += echo[i] * g }
        val from = 4400 * RATE / 1000; val to = FireSplashSpec.TOTAL_MS * RATE / 1000
        for (i in from until wet.size) wet[i] *= if (i >= to) 0.0 else Math.pow((to - i).toDouble() / (to - from), 1.5)
        val peak = wet.maxOf { abs(it) }; return FloatArray(minOf(wet.size, to)) { (wet[it] / peak * LEVEL).toFloat() }
    }
    private fun note(n: Note): DoubleArray {
        val len = n.ms * RATE / 1000; val attack = (0.006 * RATE).toInt(); val fade = (0.012 * RATE).toInt()
        val x = DoubleArray(len) { i ->
            val t = i.toDouble() / RATE; val p = 2 * PI * n.hz * t; var e = exp(-t * n.decay)
            if (i < attack) { val q = sin(i.toDouble() / attack * PI / 2); e *= q * q }; if (i >= len - fade) e *= (len - i).toDouble() / fade
            (sin(p) + 0.18 * sin(p * 3.93) * exp(-t * n.decay * 4) + 0.12 * sin(p * 0.5) * exp(-t * n.decay * 1.2)) * e
        }
        lowPass(x, 3230.0); lowPass(x, 4560.0); for (i in x.indices) x[i] *= n.gain; return x
    }
    private fun lowPass(x: DoubleArray, hz: Double) { val a = exp(-2 * PI * hz / RATE); var s = 0.0; for (i in x.indices) { s = (1 - a) * x[i] + a * s; x[i] = s } }

    fun wav(s: FloatArray): ByteArray { val o = ByteArrayOutputStream(); fun le(x: Int, n: Int) { for (k in 0 until n) o.write(x shr (8 * k) and 0xFF) }
        o.write("RIFF".toByteArray()); le(36 + s.size * 2, 4); o.write("WAVEfmt ".toByteArray()); le(16, 4); le(1, 2); le(1, 2); le(RATE, 4); le(RATE * 2, 4); le(2, 2); le(16, 2); o.write("data".toByteArray()); le(s.size * 2, 4)
        for (v in s) le((v * 32767).toInt().coerceIn(-32768, 32767), 2); return o.toByteArray() }

    @Volatile private var pool: SoundPool? = null; @Volatile private var id = 0; @Volatile private var ready = false; private var stream = 0; private var asked = 0L
    /** Made on a thread of its own, only while the setup is open: nothing else plays it. */
    fun init(ctx: Context) {
        if (pool != null) return
        val sp = SoundPool.Builder().setMaxStreams(1).setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build(); pool = sp
        // later than this it would no longer fit its picture
        sp.setOnLoadCompleteListener { _, _, status -> ready = status == 0; if (ready && asked != 0L && System.currentTimeMillis() - asked < 400) play() }
        Thread({ runCatching { val f = File(ctx.cacheDir, "roost-splash-$VERSION.wav"); if (f.length() < 64) { val t = File(ctx.cacheDir, "roost-splash.tmp"); t.writeBytes(wav(render())); t.renameTo(f) }; id = sp.load(f.path, 1) } }, "RoostSplashSound").apply { isDaemon = true }.start()
    }
    fun play() { val v = FireSounds.volume.coerceIn(0f, 1f); if (!FireSounds.enabled || v <= 0f) return; if (!ready) { asked = System.currentTimeMillis(); return }; asked = 0; stream = pool?.play(id, v, v, 1, 0, 1f) ?: 0 }
    fun stop() { asked = 0; if (stream != 0) pool?.stop(stream); stream = 0 }
}
