package app.hearth.roost

import app.hearth.roost.guard.Place
import app.hearth.roost.ui.*
import app.hearth.roost.firelight.fireGlow
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.robolectric.annotation.Config

/** Pictures of the lockscreen in every state, in Dark, AMOLED and Light. */
class ShotsLockTest : Shots() {
    private val mine = listOf(Place.UP, Place.EAST, Place.L2, Place.SOUTH, Place.R1)
    private val w by lazy { PlayLock(keeper.combination) }; private var m: LockModel? = null
    private fun lock(name: String, theme: String = "Dark", s: (Settings) -> Settings = { it }, g: Game? = game(), play: Boolean = true, wrong: Int = 0, left: Long = LockModel.FORGOTTEN_MS, still: Float? = null, before: (LockModel) -> Unit = {}) {
        make { s(it.copy(theme = theme)) }; val x = LockModel(w, keeper.combination, g, g?.art?.let { fireGlow(it, app.pal.isDark) }, play, wrong, left); m = x; w.time += 1000; before(x); show { LockScreen(app, x, { w.time }, still) }; shot(name) }
    private fun half(b: Btn): (LockModel) -> Unit = { x -> x.press("b", b, w.time); repeat(54) { x.step(10) }; x.release("b") }
    /** Held half way, and standing still for the picture. */
    private fun held(name: String, theme: String, b: Btn) { rule.mainClock.autoAdvance = false; make { it.copy(theme = theme) }; val g = game(); val x = LockModel(w, keeper.combination, g, fireGlow(art, app.pal.isDark), true); w.time += 1000; half(b)(x); rule.setContent { androidx.compose.runtime.CompositionLocalProvider(LocalClock provides ("21:47" to 82), LocalNow provides NOW) { LockScreen(app, x, { w.time }) } }; org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); rule.onRoot().captureRoboImage("build/screens/$name.png") }
    private fun ask(x: LockModel, n: Int) { x.press(Place.SOUTH, Btn.A, w.time); repeat(95) { x.step(10) }; x.release(Place.SOUTH); mine.take(n).forEach { p -> w.time += 10; x.press(p, if (p == Place.EAST) Btn.B else null, w.time); x.release(p) } }

    @Test fun wordsDark() = lock("lock_words")
    @Test fun wordsAmoled() = lock("lock_words_amoled", "AMOLED")
    @Test fun wordsLight() = lock("lock_words_light", "Light")
    @Test fun wordsFlare() = lock("lock_words_flare", s = { it.copy(accent = 11) })
    @Test fun numbersDark() = lock("lock_numbers", s = { it.copy(words = false) })
    @Test fun numbersAmoled() = lock("lock_numbers_amoled", "AMOLED", { it.copy(words = false) })
    @Test fun numbersLight() = lock("lock_numbers_light", "Light", { it.copy(words = false) })
    @Test fun withoutTheCard() = lock("lock_nogame", g = null, play = false)
    @Test fun withoutTheCardLight() = lock("lock_nogame_light", "Light", { it.copy(words = false) }, null, false)
    @Test fun missingCover() = lock("lock_nocover", g = game(cover = false))
    @Test fun aGameIsOpen() = lock("lock_gameopen", play = false)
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
    @Test fun didNotOpen() = lock("lock_notopened") { x -> start(x); w.time += 3000; x.step(10) }
    @Test fun askEmpty() { keeper.combination.save(mine); lock("ask_empty") { ask(it, 0) } }
    @Test fun askHalf() { keeper.combination.save(mine); lock("ask_half") { ask(it, 3) } }
    @Test fun askHalfAmoled() { keeper.combination.save(mine); lock("ask_half_amoled", "AMOLED") { ask(it, 3) } }
    @Test fun askHalfLight() { keeper.combination.save(mine); lock("ask_half_light", "Light") { ask(it, 3) } }
    @Test fun askWrong() { keeper.combination.save(mine); lock("ask_wrong") { x -> ask(x, 0); repeat(5) { w.time += 10; x.press(Place.UP, null, w.time); x.release(Place.UP) } } }
    @Test fun askForgotten() { keeper.combination.save(mine); lock("ask_forgotten", wrong = 6, left = 581_000) { ask(it, 1) } }
    @Test fun askForgottenLight() { keeper.combination.save(mine); lock("ask_forgotten_light", "Light", wrong = 6, left = 581_000) { ask(it, 1) } }
    /** With a picture of one's own, at Hearth's blur, sharp, and on Light. */
    private fun picture(name: String, theme: String, blur: Int) { val f = java.io.File(dir, "wallpaper").apply { mkdirs() }; java.io.File(f, "wallpaper-1.jpg").outputStream().use { scene(1600, 900).compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, it) }; lock(name, theme, { it.copy(wallpaper = "wallpaper-1.jpg", bgBlur = blur) }) }
    @Test fun ownPicture() = picture("lock_picture", "Dark", 12)
    @Test fun ownPictureAmoled() = picture("lock_picture_amoled", "AMOLED", 12)
    @Test fun ownPictureLight() = picture("lock_picture_light", "Light", 12)
    @Test fun ownPictureSharp() = picture("lock_picture_sharp", "Dark", 0)
}
