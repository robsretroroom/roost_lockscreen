package app.hearth.roost

import android.graphics.Bitmap
import android.os.Bundle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onRoot
import app.hearth.roost.firelight.fireBlur
import app.hearth.roost.firelight.fireGlow
import app.hearth.roost.ui.*
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.*
import org.junit.Test
import org.robolectric.annotation.Config
import java.io.File

/** The round 0.3.0-rc33: "Artwork of the last game" behind the lockscreen. */
class Rc33Test : Shots() {
    private fun bytes(b: Bitmap) = java.io.ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    private fun plain(c: Long, w: Int = 320, h: Int = 180) = bytes(Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { eraseColor(c.toInt()) })
    private fun names(a: String, b: () -> ByteArray) { device.arts[a] = b; device.art = Art.At(a) }
    /** Without a screen: then nothing has to be waited for but Android's own clock. */
    private fun idle(ms: Long = 300) = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(ms))
    private fun does(f: (App) -> Unit) { f(app); idle() }
    private val folder get() = File(dir, "artwork"); private fun files() = folder.list().orEmpty().toList()
    private fun colour() = app.artwork.picture?.getPixel(9, 9)
    private val red = 0xFFAA2211; private val blue = 0xFF1122AA
    private fun here(s: (Settings) -> Settings = { it }) { device.hearth = true; make(s); app.link.take(hearth); idle(900) }
    private fun row(id: String) = app.settingsPages()[0].rows.firstOrNull { it.id == id }
    private fun own() { File(dir, "wallpaper").mkdirs(); File(dir, "wallpaper/wallpaper-1.jpg").writeBytes(plain(0xFF118811)) }

    // ---- the switch ----
    @Test fun offAtFirst() { here(); assertFalse(app.s.lastArt); assertEquals(false, row("art")!!.on); assertEquals("From Hearth, blurred", row("art")!!.sub); val l = app.settingsPages()[0].rows.map { it.id }; assertEquals("at the top of its group", l.indexOf("art") + 1, l.indexOf("image")); assertEquals("Background", row("art")!!.head); assertNull(row("image")!!.head); assertNull(row("blur")); assertEquals("nobody asks Hearth for it", 0, device.artAsked); assertEquals("Using the background of the theme", row("image")!!.sub) }
    @Test fun lockedWithoutHearth() { open({ it.copy(lastArt = true) }); val r = row("art")!!; assertTrue(r.locked); assertFalse(r.lock); assertNull(r.on); assertEquals("Needs Hearth", r.sub); assertNull("as before", row("blur")); assertEquals("Using the background of the theme", row("image")!!.sub); on { it.open(SettingsPage(it, 0)); it.top!!.focus.at = "art" }; sounds.heard.clear(); press(Btn.A); assertTrue("A does nothing", sounds.heard.isEmpty()); assertTrue("the choice stays", app.s.lastArt) }
    @Test fun theWords() { names("a") { plain(red) }; here({ it.copy(lastGame = false) }); app.start(); show { Root(app) }; on { row("art")!!.press() }; assertTrue(app.s.lastArt); assertFalse("the card stays off", app.s.lastGame); assertNotNull("and the picture is there", app.artwork.picture)
        assertEquals("Shows when a game has no artwork", row("image")!!.sub); assertEquals("Softens the picture behind the lockscreen", row("blur")!!.sub); assertEquals("Softens the picture behind the lockscreen, as in Hearth. At 0 it is sharp.", row("blur")!!.about); assertNull(row("noimage"))
        device.image = plain(blue); on { it.chooseWallpaper() }; assertEquals("Image saved. It shows when a game has no artwork", app.note!!.text); assertNotNull(row("noimage")); on { row("art")!!.press() }; assertEquals("Custom image in use", row("image")!!.sub); assertEquals("Softens your custom background image", row("blur")!!.sub); on { it.chooseWallpaper() }; assertEquals("Your lockscreen has a new picture", app.note!!.text) }

    // ---- the copy ----
    @Test fun oneCopyNoLargerThanAScreen() { names("a") { bytes(scene(3000, 1500)) }; here({ it.copy(lastArt = true) }); val p = app.artwork.picture!!; assertEquals(1920, p.width); assertEquals(960, p.height); assertEquals(1, files().size); val n = files()[0]; assertTrue(n, n.startsWith("art-") && n.endsWith(".png")); val read = device.artRead
        does { it.artwork.ask() }; does { it.artwork.ask() }; assertEquals("the same picture isn't read again", read, device.artRead); assertSame(p, app.artwork.picture); names("b") { plain(red) }; does { it.artwork.ask() }; assertEquals("another game", red.toInt(), colour()); assertEquals("one copy", 1, files().size); assertNotEquals(n, files()[0]) }
    @Test fun blurredLikeAnOwnImage() { val b = bytes(scene(1600, 900)); names("a") { b }; here({ it.copy(lastArt = true) }); val want = fireBlur(android.graphics.BitmapFactory.decodeByteArray(b, 0, b.size), 12); assertTrue(want.sameAs(app.artwork.picture)); val n = files()
        does { it.change { s -> s.copy(bgBlur = 0) }; it.loadPicture() }; idle(900); assertNotEquals("another blur", n, files()); assertEquals(1, files().size); assertTrue("sharp at 0", android.graphics.BitmapFactory.decodeByteArray(b, 0, b.size).sameAs(app.artwork.picture)) }
    /** While the blur is moved nothing is made; only where it stops. Hearth's blur counts with Match Hearth, also before Hearth has answered. */
    @Test fun theBlurStandsStillFirst() { names("a") { plain(red) }; here({ it.copy(lastArt = true) }); val read = device.artRead; for (i in 13..20) { does { it.change { s -> s.copy(bgBlur = i) }; it.loadPicture() } }; assertEquals(read, device.artRead); idle(900); assertEquals(read + 1, device.artRead)
        does { it.change { s -> s.copy(matchHearth = true) }; it.link.take(hearth.copy(blur = 7)) }; idle(900); val n = files(); assertEquals(1, n.size); app = App(device, Store(dir), dir, keeper, io, sounds = sounds); idle(); val before = device.artRead; does { it.artwork.ask() }; assertEquals("Hearth didn't answer yet, and nothing is made twice", before, device.artRead); assertEquals(n, files()) }
    @Test fun afterARestartItIsThere() { names("a") { plain(red) }; here({ it.copy(lastArt = true) }); val asked = device.artAsked; app = App(device, Store(dir), dir, keeper, io, sounds = sounds); idle(); assertEquals(red.toInt(), colour()); assertEquals("without asking Hearth", asked, device.artAsked) }
    @Test fun goesWithTheSwitch() { names("a") { plain(red) }; here({ it.copy(lastArt = true) }); does { row("art")!!.press() }; assertNull(app.artwork.picture); assertFalse(folder.exists()); does { it.artwork.ask() }; assertNull(app.artwork.picture); does { row("art")!!.press() }; assertEquals(red.toInt(), colour()) }

    // ---- no artwork, and what goes wrong ----
    @Test fun withoutArtwork() { names("a") { plain(red) }; here({ it.copy(lastArt = true) }); device.art = Art.Unknown; does { it.artwork.ask() }; assertEquals("no answer: it stays", red.toInt(), colour()); device.art = Art.None; does { it.artwork.ask() }; assertNull("none, or the game is hidden", app.artwork.picture); assertTrue(files().isEmpty()) }
    @Test fun whatCantBeRead() { names("good") { plain(red) }; here({ it.copy(lastArt = true) }); val whole = bytes(scene(600, 300)); var n = 0
        for ((a, b) in listOf<Pair<String, () -> ByteArray>>("missing" to { throw java.io.FileNotFoundException("Lantern") }, "broken" to { "no picture".toByteArray() }, "empty" to { ByteArray(0) }, "half a header" to { whole.copyOf(20) }, "no memory" to { throw OutOfMemoryError("Lantern") })) { names(a, b); does { it.artwork.ask() }; does { it.artwork.ask() }; assertEquals("$a: the last good one stays", red.toInt(), colour()); assertEquals("$a: ${files()}", 1, files().size); n++; assertEquals("$a: once in the log", n, keeper.notes.size) }
        assertTrue(keeper.notes.toString(), keeper.notes.all { it.startsWith("The artwork couldn’t be read: ") && "Lantern" !in it }); names("fine") { plain(blue) }; does { it.artwork.ask() }; assertEquals("and the next one is taken", blue.toInt(), colour()) }
    @Test fun withNothingGoodBefore() { own(); names("broken") { "no".toByteArray() }; here({ it.copy(lastArt = true, wallpaper = "wallpaper-1.jpg") }); assertNull(app.artwork.picture); assertNotNull("the own image", app.picture) }
    /** More bytes than any picture has: it stops reading. */
    @Test fun withoutAnEnd() { names("endless") { ByteArray(0) }; var given = 0L; val d = object : Device by device { override fun openArt(address: String) = object : java.io.InputStream() { override fun read() = 1; override fun read(b: ByteArray, off: Int, len: Int): Int { given += len; return len } } }; here(); val a = App(d, Store(dir).also { it.save(app.s.copy(lastArt = true)) }, dir, keeper, io, sounds = sounds); rule.runOnUiThread { a.artwork.ask() }; idle(); assertNull(a.artwork.picture); assertTrue("$given", given in 60_000_000..70_000_000); assertTrue(files().isEmpty()) }
    /** Roost ended while it read a picture: that one isn't tried again, the next one is. */
    @Test fun notTwiceWhenRoostEndedOnIt() { folder.mkdirs(); File(folder, "trying").writeText("bad"); names("bad") { plain(red) }; here({ it.copy(lastArt = true) }); does { it.artwork.ask() }; assertEquals(0, device.artRead); assertNull(app.artwork.picture); assertEquals(listOf("The artwork isn’t tried again: Roost ended while it was read"), keeper.notes.toList()); names("better") { plain(blue) }; does { it.artwork.ask() }; assertEquals(blue.toInt(), colour()); assertEquals(1, files().size) }

    /** Reading takes its time: meanwhile the switch goes off, on again, and the game changes. One thing comes after the other, and the end is right. */
    private class Slow : kotlinx.coroutines.CoroutineDispatcher() { val l = ArrayDeque<Runnable>(); override fun dispatch(context: kotlin.coroutines.CoroutineContext, block: Runnable) { l += block }; fun one() = l.removeFirstOrNull()?.run() }
    private fun through(s: Slow) { repeat(60) { rule.runOnUiThread { s.one() }; idle(20) }; assertTrue(s.l.isEmpty()) }
    @Test fun offWhileItReads() { val s = Slow(); io = s; names("a") { plain(red) }; device.hearth = true; make { it.copy(lastArt = true) }; through(s); does { it.artwork.ask() }; does { it.useArt(false) }; through(s); assertNull(app.artwork.picture); assertFalse(folder.exists()); does { it.useArt(true) }; does { it.useArt(false) }; does { it.useArt(true) }; through(s); assertEquals(red.toInt(), colour()); assertEquals(1, files().size)
        names("b") { plain(blue) }; does { it.artwork.ask() }; names("a") { plain(red) }; does { it.artwork.ask() }; through(s); assertEquals("the last word counts", red.toInt(), colour()) }

    private fun said(f: (Bundle) -> Unit) = Bundle().apply { putInt("format", 1); putString("art", "content://x/art/1?t=5") }.also(f)
    @Test fun whatHearthSays() { assertEquals(Art.At("content://x/art/1?t=5"), LastGame.art(said { })); assertEquals(Art.Unknown, LastGame.art(null as Bundle?)); assertEquals("no game, or a hidden one", Art.None, LastGame.art(Bundle())); assertEquals(Art.None, LastGame.art(said { it.remove("art") })); assertEquals(Art.None, LastGame.art(said { it.putString("art", "") })) }

    // ---- on the lockscreen ----
    private val w by lazy { PlayLock(keeper.combination) }
    private fun model(g: Game? = game()) = LockModel(w, keeper.combination, g, g?.let { fireGlow(art, app.pal.isDark) }, if (g == null) NoPlay.NO_GAME else null)
    private fun px(): IntArray { settle(400); val f = File(dir, "k.png"); rule.onRoot().captureRoboImage(f); val b = android.graphics.BitmapFactory.decodeFile(f.path); return IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) } }
    /** A lockscreen that is up keeps its background, whatever Hearth says meanwhile. The next one has the new one. */
    @Test fun theBackgroundStaysWhileItIsUp() { names("a") { plain(red) }; here({ it.copy(lastArt = true) }); var m by mutableStateOf(model()); show { androidx.compose.runtime.key(m) { LockScreen(app, m, { w.time }) } }; val a = px(); names("b") { plain(blue) }; on { it.artwork.ask() }; assertEquals(blue.toInt(), colour()); assertArrayEquals("nothing changes", a, px()); rule.runOnUiThread { m = model() }; val b = px(); assertFalse("the next lockscreen", a.contentEquals(b)); device.art = Art.None; on { it.artwork.ask() }; assertArrayEquals(b, px()) }
    /** Exactly as an own image: the same picture in both ways is the same lockscreen, and it comes before the own image. */
    @Test fun sameBlurAndVeil() { val s = bytes(scene(1600, 900)); File(dir, "wallpaper").mkdirs(); File(dir, "wallpaper/wallpaper-1.jpg").writeBytes(s); names("a") { s }; here({ it.copy(wallpaper = "wallpaper-1.jpg") }); var m by mutableStateOf(model()); show { androidx.compose.runtime.key(m) { LockScreen(app, m, { w.time }) } }; val a = px(); File(dir, "wallpaper/wallpaper-2.jpg").writeBytes(plain(0xFF118811)); on { it.change { s -> s.copy(wallpaper = "") }; it.loadPicture() }; rule.runOnUiThread { m = model() }; assertFalse("the theme's", a.contentEquals(px())); on { it.useArt(true) }; rule.runOnUiThread { m = model() }; assertArrayEquals(a, px()); on { it.useWallpaper("wallpaper-2.jpg") }; rule.runOnUiThread { m = model() }; assertArrayEquals("before the own image", a, px()); device.art = Art.None; on { it.artwork.ask() }; rule.runOnUiThread { m = model() }; assertFalse("without artwork the own image", a.contentEquals(px())) }

    private fun lock(name: String, theme: String = "Dark", g: Game? = game()) { names("a") { bytes(scene(1600, 900)) }; here({ it.copy(theme = theme, lastArt = true, lastGame = g != null) }); val m = model(g); show { LockScreen(app, m, { w.time }) }; shot(name) }
    @Test fun lockDark() = lock("lock_artwork"); @Test fun lockAmoled() = lock("lock_artwork_amoled", "AMOLED"); @Test fun lockLight() = lock("lock_artwork_light", "Light")
    @Test @Config(qualifiers = SQUARE) fun lock43() = lock("lock_artwork_43"); @Test @Config(qualifiers = EVEN) fun lockSquare() = lock("lock_artwork_square"); @Test @Config(qualifiers = PHONE) fun lockPhone() = lock("lock_artwork_phone"); @Test @Config(qualifiers = PHONE_SIDE) fun lockSide() = lock("lock_artwork_phone_side")
    /** "Last played game" is off: no card, and the artwork is there all the same. */
    @Test fun lockWithoutTheCard() = lock("lock_artwork_nogame", g = null)

    private fun page(end: String) { names("a") { plain(red) }; device.hearth = true; open({ it.copy(lastArt = true, controller = 1) }) { it.link.take(hearth) }; on { it.open(SettingsPage(it, 0)); it.top!!.focus.at = "art" }; settle(600); shot("settings_art$end"); on { it.top!!.focus.at = "blur" }; settle(600); shot("settings_art_blur$end"); on { it.link.take(null) }; on { it.top!!.focus.at = "art" }; settle(600); shot("settings_art_locked$end") }
    @Test fun pageWide() = page(""); @Test @Config(qualifiers = SQUARE) fun page43() = page("_43"); @Test @Config(qualifiers = EVEN) fun pageSquare() = page("_square"); @Test @Config(qualifiers = PHONE) fun pagePhone() = page("_phone"); @Test @Config(qualifiers = PHONE_SIDE) fun pageSide() = page("_phone_side")
}
