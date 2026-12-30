package app.hearth.roost

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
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
    fun take(from: InputStream, now: Long): String? = runCatching {
        dir.mkdirs(); val raw = File(dir, "new.tmp")
        try { from.use { i -> raw.outputStream().use { i.copyTo(it) } }
            val b = decode(raw)
            val name = "wallpaper-$now.jpg"; val made = File(dir, "made.tmp"); made.outputStream().use { check(b.compress(Bitmap.CompressFormat.JPEG, 92, it)) }; check(made.renameTo(file(name))); name
        } finally { raw.delete() }
    }.getOrNull()
    /** Deletes Roost's copies, except [name]. The person's own picture is never touched. */
    fun keepOnly(name: String) { dir.listFiles()?.forEach { if (it.name.startsWith("wallpaper-") && it.name != name) it.delete() } }

    /** The picture as it is drawn, at blur [level], or null. Takes a moment the first time. */
    @Synchronized fun picture(name: String, level: Int): Bitmap? {
        if (!there(name)) return null
        kept?.let { (n, l, b) -> if (n == name && l == level) return b }
        return runCatching { BitmapFactory.decodeFile(file(name).path)?.let { if (level <= 0) it else blurred(it, level) } }.getOrNull()?.also { kept = Triple(name, level, it) }
    }

    companion object {
        const val LONGEST = 1920
        fun fit(w: Int, h: Int): Pair<Int, Int> { val f = minOf(1f, LONGEST / maxOf(w, h).toFloat()); return (w * f).roundToInt().coerceAtLeast(1) to (h * f).roundToInt().coerceAtLeast(1) }
        /** Android's newer reader: it also turns a photo the way the camera was held. */
        fun read(f: File): Bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(f)) { d, info, _ -> d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE; val (w, h) = fit(info.size.width, info.size.height); d.setTargetSize(w, h) }
        /** Hearth's blur (its BlurTransformation): made small, three box passes, and back to full size. [level] is the setting, 0 to 30. */
        fun blurred(input: Bitmap, level: Int): Bitmap {
            val w = input.width; val h = input.height; val sigma = level * w / 600f; val f = if (sigma >= 16f) 4 else if (sigma >= 6f) 2 else 1
            var small = input
            while (small.width / 2 >= w / f && f > 1) small = Bitmap.createScaledBitmap(small, small.width / 2, (small.height / 2).coerceAtLeast(1), true)
            val sw = (w / f).coerceAtLeast(1); val sh = (h / f).coerceAtLeast(1); if (small.width != sw || small.height != sh) small = Bitmap.createScaledBitmap(small, sw, sh, true)
            val px = IntArray(sw * sh); small.getPixels(px, 0, sw, 0, 0, sw, sh); val tmp = IntArray(px.size); val r = Math.round(sigma / f).coerceAtLeast(1)
            repeat(3) { pass(px, tmp, sw, sh, r, true); pass(tmp, px, sw, sh, r, false) }
            val out = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888); out.setPixels(px, 0, sw, 0, 0, sw, sh); return if (f == 1) out else Bitmap.createScaledBitmap(out, w, h, true)
        }
        /** One pass along the rows or down the columns, with the pixels of the edge repeated: no dark bands. */
        private fun pass(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int, across: Boolean) {
            val lines = if (across) h else w; val len = if (across) w else h; val step = if (across) 1 else w; val div = 2 * r + 1
            for (l in 0 until lines) { val base = if (across) l * w else l; var a = 0; var e = 0; var g = 0; var b = 0
                for (i in -r..r) { val c = src[base + step * i.coerceIn(0, len - 1)]; a += c ushr 24; e += (c shr 16) and 255; g += (c shr 8) and 255; b += c and 255 }
                for (i in 0 until len) { dst[base + step * i] = ((a / div) shl 24) or ((e / div) shl 16) or ((g / div) shl 8) or (b / div)
                    val n = src[base + step * (i + r + 1).coerceAtMost(len - 1)]; val o = src[base + step * (i - r).coerceAtLeast(0)]
                    a += (n ushr 24) - (o ushr 24); e += ((n shr 16) and 255) - ((o shr 16) and 255); g += ((n shr 8) and 255) - ((o shr 8) and 255); b += (n and 255) - (o and 255) } }
        }
    }
}
