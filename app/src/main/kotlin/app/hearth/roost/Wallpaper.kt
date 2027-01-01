package app.hearth.roost

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import app.hearth.roost.firelight.fireBlur
import java.io.File
import java.io.InputStream
import kotlin.math.roundToInt

/**
 * The person's own picture behind the lockscreen. Roost keeps a copy of its own, no larger than a screen needs, so it stays when the picture is moved or
 * deleted. It is blurred once, beforehand, the way Hearth does it and with the same setting, never while it is drawn.
 */
class Wallpaper(private val dir: File, private val decode: (File) -> Bitmap = ::read) {
    private var kept: Triple<String, Int, Bitmap>? = null
    private fun file(name: String) = File(dir, name)
    fun there(name: String) = name.isNotEmpty() && file(name).isFile

    /** Takes a copy of [from] and returns its name, or null when it is no picture. Takes a moment. */
    /** Told when a picture can't be read. */
    var failed: (Throwable) -> Unit = {}
    fun take(from: InputStream, now: Long): String? = runCatching {
        dir.mkdirs(); val raw = File(dir, "new.tmp")
        try { from.use { i -> raw.outputStream().use { i.copyTo(it) } }
            val b = decode(raw)
            val name = "wallpaper-$now.jpg"; val made = File(dir, "made.tmp"); made.outputStream().use { check(b.compress(Bitmap.CompressFormat.JPEG, 92, it)) }; check(made.renameTo(file(name))); name
        } finally { raw.delete() }
    }.onFailure { failed(it) }.getOrNull()
    /** Deletes Roost's copies, except [name]. The person's own picture is never touched. */
    fun keepOnly(name: String) { dir.listFiles()?.forEach { if (it.name.startsWith("wallpaper-") && it.name != name) it.delete() } }

    /** The picture as it is drawn, at blur [level], or null. Takes a moment the first time. */
    @Synchronized fun picture(name: String, level: Int): Bitmap? {
        if (!there(name)) return null
        kept?.let { (n, l, b) -> if (n == name && l == level) return b }
        return runCatching { BitmapFactory.decodeFile(file(name).path)?.let { if (level <= 0) it else fireBlur(it, level) } }.getOrNull()?.also { kept = Triple(name, level, it) }
    }

    companion object {
        const val LONGEST = 1920
        fun fit(w: Int, h: Int): Pair<Int, Int> { val f = minOf(1f, LONGEST / maxOf(w, h).toFloat()); return (w * f).roundToInt().coerceAtLeast(1) to (h * f).roundToInt().coerceAtLeast(1) }
        /** Android's newer reader: it also turns a photo the way the camera was held. */
        fun read(f: File): Bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(f)) { d, info, _ -> d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE; val (w, h) = fit(info.size.width, info.size.height); d.setTargetSize(w, h) }
    }
}
