package app.hearth.roost

import app.hearth.roost.guard.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.nio.file.Files
import java.util.concurrent.Executor

/** Which app was in front, and what the card and X make of it: every answer Android can give, and none. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class WhichAppTest {
    private val own = "app.hearth.roost"; private val log = ArrayList<String>()
    private fun dump(what: String) = "  mCurrentFocus=null\n  mFocusedApp=ActivityRecord{42 u0 $what t12}"
    private val home = dump("app.hearth.home/.MainActivity"); private val emulator = dump("com.retroarch.aarch64/com.retroarch.browser.retroactivity.RetroActivityFuture")
    private val nothing = "  mCurrentFocus=null\n  mFocusedApp=null"
    /** What waits beside everything that locks, until the test lets it go. */
    private val beside = ArrayList<Runnable>(); private var asked = 0; private var askedAgain = 0
    private fun which(first: () -> String?, second: () -> String?) = WhichApp(Root { c, _ -> assertEquals(Root.OPEN_APP, c); asked++; first()?.let { Out(0, it) } }, Root { c, _ -> assertEquals(Root.OPEN_APP, c); askedAgain++; second()?.let { Out(0, it) } }, Executor { beside += it }, own, log::add) { it() }
    private fun later() { val l = beside.toList(); beside.clear(); l.forEach { it.run() } }
    private val start = android.app.PendingIntent.getActivity(RuntimeEnvironment.getApplication(), 0, android.content.Intent("x"), android.app.PendingIntent.FLAG_IMMUTABLE)
    private fun game(way: Boolean = true) = Game("1", "Lantern Valley", "snes", 1, null, null, listOf("com.retroarch.aarch64"), if (way) start else null)
    /** The lockscreen, as the locker makes it out of an answer. */
    private fun lock(s: WhichApp.Seen, g: Game? = game()) = LockModel(PlayLock(), Combination(Files.createTempDirectory("roost").resolve("c.json").toFile()), g, null, LastGame.why(g, s.open?.app, true))
    private fun card(m: LockModel) = if (m.card == null) "no card" else if (m.stillRunning) "still running" else "last played"
    private fun is_(m: LockModel, card: String, x: Boolean) { assertEquals(card, card(m)); assertEquals("X", x, m.canPlay) }

    @Test fun knownAtOnce() { val s = which({ home }, { error("not asked") }).ask { error("nothing comes later") }; assertEquals(Open("app.hearth.home", 12), s.open); assertFalse(s.asking); assertTrue(beside.isEmpty()); is_(lock(s), "last played", true); assertTrue(log.isEmpty()) }
    @Test fun aGamesAppIsOpen() { val s = which({ emulator }, { null }).ask {}; is_(lock(s), "still running", false); assertEquals("the game itself is still known", "Lantern Valley", lock(s).card!!.title) }
    @Test fun noWayToStart() { val s = which({ home }, { null }).ask {}; is_(lock(s, game(false)), "no card", false); assertEquals(NoPlay.NO_WAY, LastGame.why(game(false), s.open!!.app, true)) }
    /** The second answer comes while everything locks: the card follows it. */
    private fun second(answer: String?, card: String, x: Boolean, known: String?) { for (first in listOf(null, nothing, "", dump("app.hearth.roost/.LockActivity"))) { asked = 0; askedAgain = 0; lateinit var m: LockModel; var told = 0
        val s = which({ first }, { answer }).ask { told++; m.follows(LastGame.why(m.game, it.open?.app, true)) }; assertTrue(s.asking); assertNull(s.open); assertEquals("locking didn't wait", 0, askedAgain); m = lock(s); is_(m, "no card", false)
        later(); assertEquals(1, asked); assertEquals("once, and no more", 1, askedAgain); assertEquals(1, told); assertFalse(s.asking); assertEquals(known, s.open?.app); is_(m, card, x) } }
    @Test fun aMissAnsweredTheSecondTime() = second(home, "last played", true, "app.hearth.home")
    @Test fun aMissThatTurnsOutToBeAGame() = second(emulator, "still running", false, "com.retroarch.aarch64")
    @Test fun aMissThatStays() { second(null, "no card", false, null); second(nothing, "no card", false, null) }
    /** By then Roost itself is in front: that is no answer. */
    @Test fun roostIsNoAnswer() { second(dump("app.hearth.roost/.LockActivity"), "no card", false, null); second(dump("app.hearth.roost/.MainActivity"), "no card", false, null) }
    @Test fun theSecondQuestionBreaks() { val w = WhichApp(Root { _, _ -> null }, Root { _, _ -> throw IllegalStateException() }, Executor { it.run() }, own, log::add) { it() }; var told = 0; val s = w.ask { told++ }; assertNull(s.open); assertFalse(s.asking); assertEquals(1, told)
        val full = WhichApp(Root { _, _ -> null }, Root { _, _ -> null }, Executor { throw java.util.concurrent.RejectedExecutionException() }, own, log::add) { it() }.ask {}; assertFalse(full.asking); assertNull(full.open) }
    /** The answer comes before the lockscreen is there: it begins with it. */
    @Test fun theAnswerIsFirst() { val s = which({ null }, { home }).ask {}; later(); is_(lock(s), "last played", true) }
    /** The screen goes off again while Roost is still locked: the same answer stands behind the new lockscreen, a late one too. */
    @Test fun lockedTwice() { val known = which({ home }, { null }).ask {}; repeat(2) { is_(lock(known), "last played", true) }; assertEquals("nobody asks again", 1, asked)
        lateinit var now: LockModel; val s = which({ null }, { home }).ask { now.follows(LastGame.why(now.game, it.open?.app, true)) }; now = lock(s); val old = now; now = lock(s); is_(now, "no card", false); later(); is_(now, "last played", true); is_(old, "no card", false)
        val miss = which({ null }, { dump("app.hearth.roost/.LockActivity") }).ask {}; later(); repeat(2) { is_(lock(miss), "no card", false) }; assertNull("never Roost's own name", miss.open)
        // unlocked, and the screen goes off anew
        is_(lock(which({ home }, { null }).ask {}), "last played", true) }
    /** Roost's settings in front are an app like any other, as before; only the lockscreen says nothing. */
    @Test fun roostsOwnSettings() { is_(lock(which({ dump("app.hearth.roost/.MainActivity") }, { null }).ask {}), "last played", true)
        for (a in listOf("app.hearth.roost/.LockActivity", "app.hearth.roost.debug/app.hearth.roost.LockActivity")) assertTrue(a, Root.isLock(dump(a))); for (a in listOf("app.hearth.roost/.MainActivity", "org.example/.LockActivity", "org.example/app.hearth.roost.LockActivityOther")) assertFalse(a, Root.isLock(dump(a)))
        assertFalse(Root.isLock(nothing)); assertFalse("the app behind counts, not a window over it", Root.isLock("  mCurrentFocus=Window{1 u0 app.hearth.roost/app.hearth.roost.LockActivity}\n${home}")) }
    @Test fun tryItNow() = is_(lock(WhichApp.Seen(Open(own, null))), "last played", true)
    /** What the log says about it, and that no name of a game or an app is in it. */
    @Test fun theLog() { assertEquals(listOf(null, null, "Hearth gives no way to start the game", "can’t tell which app is open", "a game’s app is open"), NoPlay.entries.map { it.words }); which({ null }, { emulator }).ask {}; later(); assertEquals(listOf("Can’t tell which app is open: asks again"), log) }
}
