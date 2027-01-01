package app.hearth.roost

import app.hearth.roost.guard.Place
import app.hearth.roost.ui.*
import app.hearth.roost.firelight.FireStartingCard
import app.hearth.roost.firelight.fireGlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.robolectric.annotation.Config

/** Pictures of the lockscreen in every state, in Dark, AMOLED and Light. */
class ShotsLockTest : Shots() {
    private val mine = listOf(Place.UP, Place.EAST, Place.L2, Place.SOUTH, Place.R1)
    private val w by lazy { PlayLock(keeper.combination) }; private var m: LockModel? = null
    private fun lock(name: String, theme: String = "Dark", s: (Settings) -> Settings = { it }, g: Game? = game(), no: NoPlay? = null, wrong: Int = 0, left: Long = LockModel.FORGOTTEN_MS, still: Float? = null, before: (LockModel) -> Unit = {}) {
        make { s(it.copy(theme = theme)) }; val x = LockModel(w, keeper.combination, g, g?.art?.let { fireGlow(it, app.pal.isDark) }, no, wrong, left); m = x; w.time += 1000; before(x); show { LockScreen(app, x, { w.time }, still) }; shot(name) }
    private fun half(b: Btn): (LockModel) -> Unit = { x -> x.press("b", b, w.time); repeat(54) { x.step(10) }; x.release("b") }
    /** Held half way, and standing still for the picture. */
    private fun held(name: String, theme: String, b: Btn) { rule.mainClock.autoAdvance = false; make { it.copy(theme = theme) }; val g = game(); val x = LockModel(w, keeper.combination, g, fireGlow(art, app.pal.isDark), null); w.time += 1000; half(b)(x); rule.setContent { androidx.compose.runtime.CompositionLocalProvider(LocalClock provides ("21:47" to 82), LocalNow provides NOW) { LockScreen(app, x, { w.time }) } }; org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); rule.onRoot().captureRoboImage("build/screens/$name.png") }
    private fun ask(x: LockModel, n: Int) { x.press(Place.SOUTH, Btn.A, w.time); repeat(95) { x.step(10) }; x.release(Place.SOUTH); mine.take(n).forEach { p -> w.time += 10; x.press(p, if (p == Place.EAST) Btn.B else null, w.time); x.release(p) } }

    @Test fun wordsDark() = lock("lock_words")
    @Test fun wordsAmoled() = lock("lock_words_amoled", "AMOLED")
    @Test fun wordsLight() = lock("lock_words_light", "Light")
    @Test fun wordsFlare() = lock("lock_words_flare", s = { it.copy(accent = 11) })
    @Test fun numbersDark() = lock("lock_numbers", s = { it.copy(words = false) })
    @Test fun numbersAmoled() = lock("lock_numbers_amoled", "AMOLED", { it.copy(words = false) })
    @Test fun numbersLight() = lock("lock_numbers_light", "Light", { it.copy(words = false) })
    @Test fun withoutTheCard() = lock("lock_nogame", g = null, no = NoPlay.NO_GAME)
    @Test fun withoutTheCardLight() = lock("lock_nogame_light", "Light", { it.copy(words = false) }, null, NoPlay.NO_GAME)
    @Test fun missingCover() = lock("lock_nocover", g = game(cover = false))
    /** "STILL RUNNING", without the line of when it was played, and without X. */
    @Test fun aGameIsOpen() = lock("lock_gameopen", no = NoPlay.GAME_OPEN)
    @Test fun aGameIsOpenAmoled() = lock("lock_gameopen_amoled", "AMOLED", no = NoPlay.GAME_OPEN)
    @Test fun aGameIsOpenLight() = lock("lock_gameopen_light", "Light", no = NoPlay.GAME_OPEN)
    @Test @Config(qualifiers = SQUARE) fun aGameIsOpenSquare() = lock("lock_gameopen_43", no = NoPlay.GAME_OPEN)
    @Test @Config(qualifiers = PHONE) fun aGameIsOpenPhone() = lock("lock_gameopen_phone", no = NoPlay.GAME_OPEN)
    /** Nobody can say what is open, or Hearth gives no way to start: exactly the lockscreen without a game. When the answer comes, exactly the usual one. */
    @Test fun nothingKnownIsNoCard() { make(); val x = LockModel(w, keeper.combination, game(), fireGlow(art, true), NoPlay.UNKNOWN_APP); val bare = LockModel(w, keeper.combination, null, null, NoPlay.NO_GAME); val usual = LockModel(w, keeper.combination, game(), fireGlow(art, true), null); var now by androidx.compose.runtime.mutableStateOf(bare); show { androidx.compose.runtime.key(now) { LockScreen(app, now, { w.time }) } }
        fun px(): IntArray { settle(400); val f = java.io.File(dir, "k.png"); rule.onRoot().captureRoboImage(f); val b = android.graphics.BitmapFactory.decodeFile(f.path); return IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) } }
        val a = px(); rule.runOnUiThread { now = x }; org.junit.Assert.assertArrayEquals("no card, no X", a, px()); rule.runOnUiThread { x.follows(NoPlay.NO_WAY) }; org.junit.Assert.assertArrayEquals(a, px()); rule.runOnUiThread { x.follows(null) }; val b = px(); org.junit.Assert.assertFalse(a.contentEquals(b)); rule.runOnUiThread { now = usual }; org.junit.Assert.assertArrayEquals("the card follows the answer", b, px()) }
    @Test @Config(qualifiers = SQUARE) fun onASquareScreen() = lock("lock_43")
    @Test @Config(qualifiers = PHONE) fun onAPhone() = lock("lock_phone")
    @Test fun halfHeldA() = held("lock_hold_a", "Dark", Btn.A)
    @Test fun halfHeldAAmoled() = held("lock_hold_a_amoled", "AMOLED", Btn.A)
    @Test fun halfHeldALight() = held("lock_hold_a_light", "Light", Btn.A)
    @Test fun halfHeldX() = held("lock_hold_x", "Dark", Btn.X)
    @Test fun halfHeldXAmoled() = held("lock_hold_x_amoled", "AMOLED", Btn.X)
    @Test fun halfHeldXLight() = held("lock_hold_x_light", "Light", Btn.X)
    private fun start(x: LockModel) { x.press("b", Btn.X, w.time); repeat(95) { x.step(10) }; x.release("b") }
    @Test fun starting() = lock("lock_starting", s = { it.copy(animations = false) }, still = 1f, before = ::start)
    @Test fun startingAmoled() = lock("lock_starting_amoled", "AMOLED", { it.copy(animations = false) }, still = 1f, before = ::start)
    @Test fun startingLight() = lock("lock_starting_light", "Light", { it.copy(animations = false) }, still = 1f, before = ::start)
    /** Neither artwork nor cover, and a picture of one's own: it has given way to the plain warm room. */
    @Test fun startingPlain() { own(); lock("lock_starting_plain", s = { it.copy(animations = false, wallpaper = "wallpaper-1.jpg") }, g = bare(false), still = 1f, before = ::start) }
    /** The last picture of the glide and the kit's own Starting card, which Cauldron and Skewer go on with, are the same: nothing jumps. */
    private fun arrives(g: Game) { own(); make { it.copy(animations = false, wallpaper = "wallpaper-1.jpg") }; val glow = (g.art ?: g.cover)?.let { fireGlow(it, true) }; val x = LockModel(w, keeper.combination, g, glow, null); w.time += 1000; start(x); var step by androidx.compose.runtime.mutableStateOf(0)
        show { when (step) { 0 -> LockScreen(app, x, { w.time }, 0.9999f); 1 -> LockScreen(app, x, { w.time }, 1f); else -> Units(app) { FireStartingCard(g.title, g.cover, glow, app.pal, animate = false) } } }
        val l = (0..2).map { i -> rule.runOnUiThread { step = i }; settle(); val f = java.io.File(dir, "step$i.png"); rule.onRoot().captureRoboImage(f); android.graphics.BitmapFactory.decodeFile(f.path) }
        fun far(a: android.graphics.Bitmap, b: android.graphics.Bitmap): Int { var n = 0; for (y in 0 until a.height step 2) for (i in 0 until a.width step 2) { val p = a.getPixel(i, y); val q = b.getPixel(i, y); if ((0..16 step 8).any { kotlin.math.abs((p shr it and 255) - (q shr it and 255)) > 24 }) n++ }; return n }
        org.junit.Assert.assertEquals("exactly the kit's", 0, far(l[1], l[2])); org.junit.Assert.assertTrue("nothing jumps when the card arrives: ${far(l[0], l[1])}", far(l[0], l[1]) < 150) }
    /** A game without artwork, with or without a cover. */
    private fun bare(cover: Boolean) = game(cover = cover).let { Game(it.id, it.title, it.system, it.lastPlayed, it.cover, null, it.packages, it.start) }
    @Test fun arrivesWithArtwork() = arrives(game())
    @Test fun arrivesWithACover() = arrives(bare(true))
    @Test fun arrivesWithoutAnything() = arrives(bare(false))
    @Test fun didNotOpen() = lock("lock_notopened") { x -> start(x); w.time += 3000; x.step(10) }
    @Test fun askEmpty() { keeper.combination.save(mine); lock("ask_empty") { ask(it, 0) } }
    @Test fun askHalf() { keeper.combination.save(mine); lock("ask_half") { ask(it, 3) } }
    @Test fun askHalfAmoled() { keeper.combination.save(mine); lock("ask_half_amoled", "AMOLED") { ask(it, 3) } }
    @Test fun askHalfLight() { keeper.combination.save(mine); lock("ask_half_light", "Light") { ask(it, 3) } }
    @Test fun askWrong() { keeper.combination.save(mine); lock("ask_wrong") { x -> ask(x, 0); repeat(5) { w.time += 10; x.press(Place.UP, null, w.time); x.release(Place.UP) } } }
    @Test fun askForgotten() { keeper.combination.save(mine); lock("ask_forgotten", wrong = 6, left = 581_000) { ask(it, 1) } }
    @Test fun askForgottenLight() { keeper.combination.save(mine); lock("ask_forgotten_light", "Light", wrong = 6, left = 581_000) { ask(it, 1) } }
    /** With a picture of one's own, at Hearth's blur, sharp, and on Light. */
    private fun own() { val f = java.io.File(dir, "wallpaper").apply { mkdirs() }; java.io.File(f, "wallpaper-1.jpg").outputStream().use { scene(1600, 900).compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, it) } }
    private fun picture(name: String, theme: String, blur: Int) { own(); lock(name, theme, { it.copy(wallpaper = "wallpaper-1.jpg", bgBlur = blur) }) }
    @Test fun ownPicture() = picture("lock_picture", "Dark", 12)
    @Test fun ownPictureAmoled() = picture("lock_picture_amoled", "AMOLED", 12)
    @Test fun ownPictureLight() = picture("lock_picture_light", "Light", 12)
    @Test fun ownPictureSharp() = picture("lock_picture_sharp", "Dark", 0)
    private fun asked(end: String) { keeper.combination.save(mine); lock("ask_empty$end") { ask(it, 0) }; val x = m!!; rule.runOnUiThread { mine.take(3).forEach { p -> w.time += 10; x.press(p, if (p == Place.EAST) Btn.B else null, w.time); x.release(p) } }; shot("ask_half$end") }
    private fun forgotten(end: String) { keeper.combination.save(mine); lock("ask_forgotten$end", wrong = 6, left = 581_000) { ask(it, 1) } }
    private fun wrong(end: String) { keeper.combination.save(mine); lock("ask_wrong$end") { x -> ask(x, 0); repeat(5) { w.time += 10; x.press(Place.UP, null, w.time); x.release(Place.UP) } } }
    @Test @Config(qualifiers = SQUARE) fun forgottenSquare() = forgotten("_43"); @Test @Config(qualifiers = EVEN) fun forgottenEven() = forgotten("_square"); @Test @Config(qualifiers = PHONE) fun forgottenPhone() = forgotten("_phone"); @Test @Config(qualifiers = PHONE_SIDE) fun forgottenSide() = forgotten("_phone_side")
    /** With numbers for the time the header says it while the clock makes room. */
    @Test @Config(qualifiers = SQUARE) fun askNumbers() { keeper.combination.save(mine); lock("ask_numbers_43", s = { it.copy(words = false) }) { ask(it, 1) } }
    @Test @Config(qualifiers = SQUARE) fun wrongSquare() = wrong("_43"); @Test @Config(qualifiers = EVEN) fun wrongEven() = wrong("_square"); @Test @Config(qualifiers = PHONE) fun wrongPhone() = wrong("_phone")
    @Test @Config(qualifiers = SQUARE) fun askSquare() = asked("_43"); @Test @Config(qualifiers = EVEN) fun askEven() = asked("_square"); @Test @Config(qualifiers = PHONE) fun askPhone() = asked("_phone"); @Test @Config(qualifiers = PHONE_SIDE) fun askSide() = asked("_phone_side")
    private fun shapes(end: String) { lock("lock_words_light$end", "Light") }
    private fun shapesAmoled(end: String) { lock("lock_words_amoled$end", "AMOLED") }
    @Test @Config(qualifiers = SQUARE) fun light43() = shapes("_43"); @Test @Config(qualifiers = EVEN) fun lightEven() = shapes("_square"); @Test @Config(qualifiers = PHONE) fun lightPhone() = shapes("_phone"); @Test @Config(qualifiers = PHONE_SIDE) fun lightSide() = shapes("_phone_side")
    @Test @Config(qualifiers = SQUARE) fun amoled43() = shapesAmoled("_43"); @Test @Config(qualifiers = EVEN) fun amoledEven() = shapesAmoled("_square"); @Test @Config(qualifiers = PHONE) fun amoledPhone() = shapesAmoled("_phone"); @Test @Config(qualifiers = PHONE_SIDE) fun amoledSide() = shapesAmoled("_phone_side")
}
