package app.hearth.roost

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.hearth.roost.firelight.fireBlur
import java.io.File
import java.io.InputStream
import java.security.MessageDigest

/** What Hearth says about the background of the game played last. */
sealed interface Art {
    /** Hearth didn't answer, this time. */
    data object Unknown : Art
    /** There is none: no game, a hidden one, one without artwork, or no Hearth. */
    data object None : Art
    /** Its [address] changes with the game and with the picture. */
    data class At(val address: String) : Art
}

/**
 * "Artwork of the last game" behind the lockscreen: one copy of Roost's own, blurred beforehand, so the lockscreen never waits for it. It is asked for apart from the game,
 * never while the lockscreen opens. Whatever goes wrong here, the last good background stays. Everything public is for the main thread.
 */
class Artwork(private val dir: File, private val decode: (File) -> Bitmap, private val look: () -> Art, private val open: (String) -> InputStream?, private val on: () -> Boolean, private val blur: () -> Int, private val work: (() -> Made, (Made) -> Unit) -> Unit, private val note: (String) -> Unit) {
    /** The copy, ready to draw. */
    var picture by mutableStateOf<Bitmap?>(null); private set
    /** [name] is that of the copy, "" for none. [stays]: everything is as it was. */
    class Made(val name: String, val picture: Bitmap?, val stays: Boolean = false)
    private var name = ""; private var loaded = false; private var busy = false; private var again = false; private var told = ""
    private val stays = Made("", null, stays = true); private val nothing = Made("", null)

    /** At the start: the copy that lies there. Nobody is asked for it. */
    fun load() { if (!on()) { loaded = true; off(); return }; busy = true; work({ runCatching { copies().maxByOrNull { it.lastModified() }?.let { f -> read(f)?.let { Made(f.name, it) } } }.getOrNull() ?: nothing }) { m -> loaded = true; next(m) } }
    /** Asks Hearth, and makes the copy anew when the game, its picture or the blur is another one. */
    fun ask() {
        if (!on()) return; if (busy) { again = true; return }
        busy = true; val has = name; val level = blur()
        work({ runCatching { make(has, level) }.getOrElse { e -> failed(e); stays } }) { m -> next(m) }
    }
    /** One thing after the other: whatever was asked for meanwhile comes now. */
    private fun next(m: Made) { busy = false; if (!on()) { off(); return }; if (!m.stays) take(m); if (again) { again = false; ask() } }
    /** The switch went off: nothing of it stays. */
    fun off() { take(nothing); again = false; if (busy) return; busy = true; work({ runCatching { dir.deleteRecursively() }; nothing }) { busy = false; if (on()) ask() } }
    private fun take(m: Made) { name = m.name; picture = m.picture }

    private fun make(has: String, level: Int): Made {
        val at = when (val a = look()) { Art.Unknown -> return stays; Art.None -> { dir.deleteRecursively(); return nothing }; is Art.At -> a.address }
        val n = PRE + MessageDigest.getInstance("SHA-256").digest("$at $level".toByteArray()).joinToString("") { "%02x".format(it) }.take(32) + ".png"
        if (n == has) return stays
        val there = File(dir, n); if (there.isFile) read(there)?.let { keepOnly(n); return Made(n, it) }
        // Roost ended while it read exactly this picture: it isn't tried again until it changes
        val trying = File(dir, TRYING); if (trying.isFile && trying.readText() == at) { tell(at, "The artwork isn’t tried again: Roost ended while it was read"); return stays }
        dir.mkdirs(); trying.writeText(at); reading = at
        val raw = File(dir, "new.tmp"); val made = File(dir, "made.tmp")
        try {
            (open(at) ?: throw java.io.FileNotFoundException()).use { i -> raw.outputStream().use { o -> val b = ByteArray(65_536); var all = 0L; while (true) { val r = i.read(b); if (r < 0) break; all += r; check(all <= MOST) { "too large" }; o.write(b, 0, r) } } }
            val b = fireBlur(decode(raw), level); made.outputStream().use { check(b.compress(Bitmap.CompressFormat.PNG, 100, it)) }; check(made.renameTo(there)); keepOnly(n); return Made(n, b)
        } finally { raw.delete(); made.delete(); trying.delete() }
    }
    private var reading = ""
    private fun failed(e: Throwable) = tell(reading, "The artwork couldn’t be read: ${e.javaClass.simpleName}")
    /** Once for each picture, and never with a name. */
    private fun tell(at: String, text: String) { if (told != at) { told = at; note(text) } }
    private fun copies() = dir.listFiles().orEmpty().filter { it.name.startsWith(PRE) }
    private fun keepOnly(n: String) = copies().forEach { if (it.name != n) it.delete() }
    private fun read(f: File): Bitmap? = BitmapFactory.decodeFile(f.path)

    /** The picture for the lockscreen [m]: the one it began with, until it is gone. Another one waits for the next lockscreen. */
    fun behind(m: Any): Bitmap? { val p = picture; if (!loaded) return p; if (m !in kept) kept[m] = p; return kept[m] }
    private val kept = java.util.WeakHashMap<Any, Bitmap?>()

    private companion object { const val PRE = "art-"; const val TRYING = "trying"; /** No real picture has more bytes. */ const val MOST = 64L * 1024 * 1024 }
}
