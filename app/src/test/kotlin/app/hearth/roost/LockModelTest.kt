package app.hearth.roost

import app.hearth.roost.LockModel.Phase
import app.hearth.roost.guard.Combination
import app.hearth.roost.guard.Place
import app.hearth.roost.guard.Place.*
import app.hearth.roost.ui.Btn
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files

/** What the lockscreen does with every press, step by step, without a picture. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class LockModelTest {
    private val dir = Files.createTempDirectory("roost").toFile(); private val c = Combination(File(dir, "c.json")); private val w = PlayLock(c); private val mine = listOf(UP, EAST, L2, SOUTH)
    private fun game() = Game("1", "A game", "snes", 1, null, null, listOf("com.retroarch"), null)
    private fun make(play: Boolean = true, wrong: Int = 0, left: Long = LockModel.FORGOTTEN_MS) = LockModel(w, c, game(), null, if (play) null else NoPlay.GAME_OPEN, wrong, left).also { w.time += 1000 }
    private val roles = mapOf(SOUTH to Btn.A, EAST to Btn.B, WEST to Btn.X, NORTH to Btn.Y)
    private fun LockModel.down(p: Place, r: Btn? = roles[p], at: Long = w.time) = press(p, r, at)
    private fun LockModel.go(ms: Int) = repeat(ms / 10) { w.time += 10; step(10) }
    private fun LockModel.tap(p: Place) { down(p); go(80); release(p) }
    private fun LockModel.hold(p: Place) { down(p); go(950); release(p) }

    // ---- holding ----
    @Test fun aFullHoldUnlocks() { val m = make(); m.down(SOUTH); m.go(890); assertEquals(Phase.REST, m.phase); assertTrue(m.share > 0.95f); m.go(20); assertEquals(Phase.DONE, m.phase); assertEquals("free at once", 1, w.free); assertEquals(listOf("select"), w.heard)
        assertEquals("the press doesn't reach the game: it stays until the button is let go", 0, w.left); m.release(SOUTH); assertEquals(1, w.left) }
    @Test fun lettingGoRunsBack() { val m = make(); m.down(SOUTH); m.go(600); m.release(SOUTH); m.go(100); assertTrue(m.share in 0.25f..0.4f); m.go(120); assertEquals(0f, m.share); assertEquals(0, w.free); assertTrue(w.heard.isEmpty()); assertFalse("nothing moves any more", m.moving) }
    @Test fun aFullHoldTakesNineTenths() { val m = make(); m.down(SOUTH); var t = 0; while (m.phase == Phase.REST) { m.go(10); t += 10; assertTrue(t < 2000) }; assertEquals(900, t, 20) }
    private fun assertEquals(a: Int, b: Int, d: Int) = assertTrue("$b is not about $a", kotlin.math.abs(a - b) <= d)
    @Test fun oneAfterTheOther() { val m = make(); m.down(SOUTH); m.go(500); m.release(SOUTH); m.down(WEST); assertEquals(Btn.X, m.which); assertEquals("the other one begins at nought", 0f, m.share); m.go(950); assertEquals(Phase.STARTING, m.phase) }
    @Test fun otherButtonsDoNothing() { val m = make(); for (p in listOf(EAST, NORTH, UP, L1, R2)) m.hold(p); assertEquals(Phase.REST, m.phase); assertEquals(0, w.free) }
    /** Only a press that begins on the lockscreen counts. */
    @Test fun aButtonAlreadyDownWhenItWoke() { val m = make(); val before = w.time; w.time += 500; m.woke(); m.down(SOUTH, at = before); m.go(2000); assertEquals(0f, m.share); assertEquals(0, w.free); m.release(SOUTH); m.hold(SOUTH); assertEquals(1, w.free) }
    @Test fun wakingBeginsAnew() { val m = make(); m.down(SOUTH); m.go(500); m.lost(); m.woke(); m.go(2000); assertEquals(0f, m.share); assertEquals(0, w.free) }
    /** Android pauses and resumes the window for a moment, and the button stays with it: the hold goes on. */
    @Test fun aMomentsPauseIsNoWaking() { c.save(mine); val m = make(); m.woke(); w.time += 100; m.down(SOUTH); m.go(500); m.woke(); m.go(450); m.release(SOUTH); assertEquals(Phase.COMBINATION, m.phase); m.tap(UP); m.woke(); assertEquals(1, m.entered) }
    /** A busy device draws hardly a picture: what counts is how long the button was down. */
    @Test fun fewPicturesStillCount() { val m = make(); m.down(SOUTH); w.time += 1000; m.step(16); assertEquals(Phase.REST, m.phase); m.release(SOUTH); assertEquals(1, w.free); assertEquals(1, w.left); val n = make(); n.down(SOUTH); w.time += 700; n.release(SOUTH); assertEquals("too short stays too short", 1, w.free) }
    @Test fun aReleaseThatNeverComes() { val m = make(); m.down(SOUTH); m.go(950); assertEquals(1, w.free); m.go(3100); assertEquals("it leaves by itself", 1, w.left) }
    @Test fun theWindowLosesItsButtons() { val m = make(); m.down(SOUTH); m.go(400); m.lost(); m.go(2000); assertEquals(0, w.free); assertEquals(0f, m.share) }
    @Test fun aFingerHoldsToo() { val m = make(); m.press("finger A", Btn.A, w.time); m.go(950); assertEquals(0, w.left); m.release("finger A"); assertEquals(1, w.left) }
    @Test fun swappedLetters() { val m = make(); m.down(EAST, Btn.A); m.go(950); m.release(EAST); assertEquals(1, w.left); val n = make(); n.down(SOUTH, Btn.B); n.go(950); assertEquals(1, w.free) }

    // ---- the last game ----
    @Test fun theGameStarts() { val m = make(); m.down(WEST); m.go(950); assertEquals(Phase.STARTING, m.phase); assertEquals(listOf("launch"), w.heard); assertEquals("not before the button is let go", 0, w.played); m.release(WEST); assertEquals(1, w.played); assertEquals("still the lockscreen", 0, w.free); m.go(800); assertTrue(m.covered()); assertTrue("the picture stays as it is", m.started); assertEquals("not free before the picture goes", 0, w.free); assertFalse("once", m.covered()); m.opened(); assertEquals(1, w.free) }
    /** Hearth's small screen came and went, and no game followed: the lockscreen as before, and it says so. */
    @Test fun theGameIsGoneAgain() { c.save(mine); val m = make(); m.hold(WEST); mine.forEach { m.tap(it) }; m.go(300); assertTrue(m.covered()); m.arrives(); assertTrue(m.arrived); m.notOpened(); assertEquals(Phase.REST, m.phase); assertFalse(m.started); assertFalse(m.arrived); assertEquals("The game didn’t open", m.note); assertEquals("and it is still locked", 0, w.free); assertEquals(1, w.notOpened); w.time += 10; m.hold(SOUTH); assertEquals("the combination is asked for again", Phase.COMBINATION, m.phase); mine.forEach { m.tap(it) }; assertEquals(1, w.free) }
    @Test fun nothingArrivesBeforeItStarts() { val m = make(); m.arrives(); assertFalse(m.arrived) }
    @Test fun theGameDoesNotOpen() { val m = make(); m.hold(WEST); m.go(2400); assertEquals(Phase.STARTING, m.phase); m.go(200); assertEquals(Phase.REST, m.phase); assertEquals("The game didn’t open", m.note); assertEquals(listOf("launch", "notify"), w.heard); assertEquals("and it stays locked", 0, w.free); assertEquals("nobody listens any more", 1, w.notOpened); assertFalse(m.covered()); m.hold(SOUTH); assertEquals(1, w.left) }
    @Test fun hearthCanNotBeAsked() { w.canAsk = false; val m = make(); m.hold(WEST); m.go(50); assertEquals(Phase.REST, m.phase); assertNotNull(m.note) }
    @Test fun xIsHidden() { val m = make(play = false); m.hold(WEST); assertEquals(Phase.REST, m.phase); assertEquals(0, w.played); assertTrue(w.heard.isEmpty()) }

    // ---- the combination ----
    @Test fun firstHoldThenTheButtons() { c.save(mine); val m = make(); m.hold(SOUTH); assertEquals(Phase.COMBINATION, m.phase); assertEquals(0, w.free); assertEquals("the button that was held is no press", 0, m.entered); for ((i, p) in mine.dropLast(1).withIndex()) { m.tap(p); assertEquals(i + 1, m.entered) }; assertTrue("not a sound", w.heard.isEmpty())
        m.down(SOUTH); assertEquals("it checks by itself", Phase.DONE, m.phase); assertEquals(1, w.free); assertEquals(0, w.left); m.release(SOUTH); assertEquals(1, w.left); assertEquals(listOf("select"), w.heard) }
    @Test fun forTheGameToo() { c.save(mine); val m = make(); m.hold(WEST); assertEquals(Phase.COMBINATION, m.phase); mine.forEach { m.tap(it) }; assertEquals(Phase.STARTING, m.phase); assertEquals(1, w.played); assertEquals(listOf("launch"), w.heard) }
    @Test fun aWrongOneClearsItself() { c.save(mine); val m = make(); m.hold(SOUTH); listOf(UP, UP, UP, UP).forEach { m.tap(it) }; assertEquals(0, m.entered); assertEquals(1, m.wrong); assertEquals("That was not it", m.note); assertEquals(listOf("notify"), w.heard); assertEquals(1, w.kept.first); mine.forEach { m.tap(it) }; assertEquals(1, w.left); assertEquals("and the tries are forgotten", 0, w.kept.first) }
    /** B: short it is a press, long it starts over, and long with nothing entered it goes back. */
    @Test fun shortAndLongB() { c.save(mine); val m = make(); m.hold(SOUTH); m.tap(UP); m.tap(EAST); assertEquals(2, m.entered); m.down(EAST); m.go(950); assertEquals(0, m.entered); assertEquals(Phase.COMBINATION, m.phase); m.release(EAST); assertEquals("the long one wasn't also a press", 0, m.entered); m.hold(EAST); assertEquals(Phase.REST, m.phase) }
    @Test fun rollingFromB() { c.save(mine); val m = make(); m.hold(SOUTH); m.tap(UP); m.down(EAST); m.go(50); m.down(L2); m.release(EAST); m.release(L2); assertEquals("in the order they went down", 3, m.entered); m.tap(SOUTH); assertEquals(Phase.DONE, m.phase) }
    @Test fun aHeldButtonIsOnePress() { c.save(mine); val m = make(); m.hold(SOUTH); m.down(UP); repeat(20) { m.down(UP); m.go(50) }; assertEquals(1, m.entered) }
    @Test fun wakingForgetsWhatWasEntered() { c.save(mine); val m = make(); m.hold(SOUTH); m.tap(UP); m.lost(); m.woke(); assertEquals(Phase.REST, m.phase); assertEquals(0, m.entered) }
    @Test fun nothingCountsWhileItCompares() { c.save(mine); w.wait = true; val m = make(); m.hold(SOUTH); mine.forEach { m.tap(it) }; m.tap(UP); m.tap(UP); assertEquals(4, m.entered); w.later!!(); assertEquals(Phase.DONE, m.phase); assertEquals(1, w.left) }
    @Test fun swappedLettersChangeNoCombination() { c.save(mine); val m = make(); m.down(EAST, Btn.A); m.go(950); m.release(EAST); val swapped = mapOf(SOUTH to Btn.B, EAST to Btn.A); for (p in mine) { m.down(p, swapped[p]); m.go(60); m.release(p) }; assertEquals("the place counts, not the letter", 1, w.left) }

    // ---- forgotten ----
    @Test fun afterFiveWrongTries() { c.save(mine); val m = make(); m.second(); assertFalse(m.forgotten); m.hold(SOUTH); repeat(4) { repeat(4) { m.tap(UP) } }; assertFalse(m.forgotten); m.second(); assertEquals(LockModel.FORGOTTEN_MS, m.left); repeat(4) { m.tap(UP) }; assertTrue(m.forgotten)
        repeat(599) { m.second() }; assertEquals(1000L, m.left); assertEquals(0, w.removed); m.second(); assertEquals(1, w.removed); assertFalse(c.set); assertEquals(1, w.free); assertEquals(1, w.left); assertEquals(0 to LockModel.FORGOTTEN_MS, w.kept) }
    /** Only with the screen on does the clock run, and it goes on where it was after a new start. */
    @Test fun theTenMinutesGoOn() { c.save(mine); val m = make(wrong = 5, left = 30_000); assertTrue(m.forgotten); repeat(12) { m.second() }; assertEquals(5 to 20_000L, w.kept); w.time += 3_600_000; assertEquals("asleep nothing counts", 18_000L, m.left); val n = make(wrong = w.kept.first, left = w.kept.second); repeat(20) { n.second() }; assertEquals(1, w.left) }
    @Test fun theRightOneStillCounts() { c.save(mine); val m = make(wrong = 7, left = 5_000); m.hold(SOUTH); mine.forEach { m.tap(it) }; assertEquals(1, w.left); assertTrue(c.set) }
    @Test fun withoutACombinationNoClock() { val m = make(wrong = 9, left = 1_000); assertFalse(m.forgotten); m.second(); assertEquals(0, w.left) }
}
