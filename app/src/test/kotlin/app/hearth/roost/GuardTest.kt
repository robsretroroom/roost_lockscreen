package app.hearth.roost

import app.hearth.roost.guard.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** Turning on and off, the noting and restoring of Android's lockscreen, crashes, root that is gone, and the PIN. */
class GuardTest {
    private val a = StandIn(Files.createTempDirectory("roost").toFile()); private val w = PlayWorld(); private val log = Log(File(a.dir, "log.txt")) { w.now }; private val file = File(a.dir, "guard.json")
    private fun make() = Guard(file, a.root, Blocker(File(a.dir, "guard"), a.root, log, { 4242424 }), w, log)
    private val g = make()
    private val lock get() = a.lock.readText().trim()
    @After fun away() = a.gone()

    // ---- Android's lockscreen ----
    @Test fun offAndBackAsItWas() { assertNull(g.turnOn()); assertEquals("true", lock); assertEquals("on", g.state.before); assertTrue(w.listening); assertTrue(g.turnOff(Off.USER)); assertEquals("false", lock); assertEquals("", g.state.before); assertFalse(w.listening); assertTrue("nobody has to be told", w.told.isEmpty()) }
    @Test fun wasOffAndStaysOff() { a.lock.writeText("true"); assertNull(g.turnOn()); assertEquals("off", g.state.before); assertTrue(g.turnOff(Off.USER)); assertEquals("true", lock); assertEquals(0, a.said(Root.LOCK_ON)) }
    @Test fun notedBeforeItIsTouched() { var noted: String? = null; val r = Root { c, t -> if (c == Root.LOCK_OFF) noted = file.readText(); a.shell.run(c, t) }; Guard(file, r, Blocker(File(a.dir, "guard"), r, log, { 4242424 }), w, log).turnOn(); assertTrue(noted!!.contains("\"before\":\"on\"")) }
    /** A second "on" finds it already off, by Roost itself: the first note stays. */
    @Test fun theFirstNoteStays() { assertNull(g.turnOn()); assertNull(make().turnOn()); assertEquals("on", make().state.before); assertTrue(make().turnOff(Off.USER)); assertEquals("false", lock) }
    @Test fun aRefusalChangesNothing() { a.noLock.writeText(""); assertEquals(Refusal.LOCK, g.turnOn()); assertFalse(g.state.on); assertEquals("false", lock); assertEquals("", g.state.before); assertFalse(w.listening) }

    // ---- what is in the way ----
    @Test fun withAPinItStaysOff() { w.pin = true; assertEquals(Refusal.PIN, g.turnOn()); assertFalse(g.state.on); assertEquals("nothing was touched", 0, a.calls.readLines().size) }
    @Test fun aPinSetLaterTurnsItOff() { assertNull(g.turnOn()); w.pin = true; assertFalse(g.beforeLock()); assertFalse(g.state.on); assertEquals("false", lock); assertTrue(w.told.single().second.contains("PIN, pattern or password")) }
    @Test fun withoutRootOrOverlay() { a.noRoot.writeText(""); assertEquals(Refusal.ROOT, g.turnOn()); a.noRoot.delete(); w.over = false; assertEquals(Refusal.OVERLAY, g.turnOn()); w.over = true; assertNull(g.turnOn()); w.over = false; assertFalse(g.beforeLock()); assertEquals("false", lock); assertEquals(1, w.told.size) }

    // ---- it turns itself off ----
    @Test fun twoCrashesWithinFiveMinutes() { assertNull(g.turnOn()); g.crashed(); val b = make(); b.atStart(); assertTrue("one is forgiven", b.state.on); assertTrue(b.beforeLock()); w.now += 4 * 60_000; b.crashed(); val c = make(); c.atStart(); assertFalse(c.state.on); assertEquals("false", lock); assertFalse(w.listening); assertEquals("CRASHED", c.state.why)
        assertTrue(w.told.single().second.contains("twice within five minutes")); assertTrue(w.told.single().second.contains("back as it was")); w.now += 1000; assertNull("a new start counts from nought", c.turnOn()); make().atStart(); assertTrue(make().state.on) }
    @Test fun twoCrashesFarApart() { assertNull(g.turnOn()); g.crashed(); w.now += 6 * 60_000; g.crashed(); val b = make(); b.atStart(); assertTrue(b.state.on); assertTrue(w.told.isEmpty()) }
    /** Android's own list counts too, also when it stopped answering; the same crash noted by both is one. */
    @Test fun androidsListCounts() { assertNull(g.turnOn()); g.crashed(); w.left = listOf(w.now + 300); var b = make(); b.atStart(); assertTrue(b.state.on); w.now += 60_000; w.left = w.left + (w.now - 500); b = make(); b.atStart(); assertFalse(b.state.on) }
    @Test fun notDrawnInTime() { assertNull(g.turnOn()); g.turnOff(Off.NOT_DRAWN); assertEquals("false", lock); assertTrue(w.told.single().second.contains("within five seconds")) }
    /** Without root nothing can be put back: it says so, keeps the note, and does it as soon as there is root again. */
    @Test fun rootIsGone() { assertNull(g.turnOn()); a.noRoot.writeText(""); assertFalse(g.beforeLock()); assertFalse(g.state.on); assertEquals("true", lock); assertTrue(g.state.owed); assertEquals("on", g.state.before); assertTrue(w.told.single().second.contains("could not be brought back"))
        make().atStart(); assertEquals("still no root, nothing new to say", 1, w.told.size); a.noRoot.delete(); val b = make(); b.atStart(); assertEquals("false", lock); assertFalse(b.state.owed); assertEquals("", b.state.before); assertTrue(w.told.last().first.contains("is back")) }
    /** Right after a restart Magisk may still be starting: Roost waits and stays on. Later, no root means no root. */
    @Test fun rootIsLateAfterARestart() { assertNull(g.turnOn()); a.noRoot.writeText(""); w.running = 40_000; assertFalse("no lockscreen this time", g.beforeLock()); assertTrue(g.state.on); assertEquals("true", lock); assertTrue(w.told.isEmpty()); a.noRoot.delete(); assertTrue(g.beforeLock()); a.noRoot.writeText(""); w.running = 200_000; assertFalse(g.beforeLock()); assertFalse(g.state.on) }
    @Test fun endedByTheWatcherCountsAsACrash() { assertNull(g.turnOn()); val f = File(a.dir, "guard/freed").apply { parentFile!!.mkdirs() }; f.writeText("7 hanging"); make().atStart(); assertTrue(make().state.on); w.now += 60_000; f.writeText("8 hanging"); val b = make(); b.atStart(); assertFalse(b.state.on); assertEquals("CRASHED", b.state.why) }
    @Test fun whereTheButtonsGo() { assertEquals(Root.Focus.APP, Root.where("  mCurrentFocus=Window{7a u0 org.example/org.example.Main}\n  mFocusedApp=x")); assertEquals(Root.Focus.LOCK, Root.where("  mCurrentFocus=Window{7a u0 app.hearth.roost/app.hearth.roost.LockActivity}")); assertEquals(Root.Focus.NOWHERE, Root.where("  mCurrentFocus=null\n  mFocusedApp=ActivityRecord{1 u0 org.example/.Main t1}")) }
    @Test fun afterARestartOfAndroid() { assertNull(g.turnOn()); val b = make(); assertTrue(b.state.on); b.atStart(); assertTrue(b.state.on); assertFalse("nothing is blocked by itself", b.blocker.blocked); assertEquals(0, a.blocks) }
    @Test fun aBrokenFileMeansOff() { file.writeText("{ half"); assertFalse(make().state.on) }

    // ---- the helper and the Home button ----
    @Test fun whatRunsWhileItIsOn() { val dir = File(a.dir, "guard"); val s = Stay(dir, "app.hearth.roost", a.root, log) { 4242424 }; val h = Guard(file, a.root, Blocker(dir, a.root, log, { 4242424 }), w, log, s); w.mayHome = false; assertNull("no Home button, but Roost is on", h.turnOn()); assertTrue(h.state.on); assertEquals("asked for once", 1, a.said("pm grant app.hearth.roost android.permission.WRITE_SECURE_SETTINGS"))
        waitUntil("the helper runs") { a.helpers().size == 1 }; w.mayHome = true; h.settle(); assertTrue(w.home); waitUntil("one helper, never two") { a.helpers().size == 1 }; assertTrue(h.turnOff(Off.USER)); assertFalse(w.home); waitUntil("and it ends with Roost") { a.helpers().isEmpty() }; assertEquals("false", lock) }
    /** Stopped twice within five minutes: the helper let it be, and the next time Roost opens it knows. */
    @Test fun stoppedTwice() { val dir = File(a.dir, "guard"); val s = Stay(dir, "app.hearth.roost", a.root, log) { 4242424 }; fun next() = Guard(file, a.root, Blocker(dir, a.root, log, { 4242424 }), w, log, s)
        assertNull(next().turnOn()); File(dir, "gaveup").writeText("7"); val h = next(); h.atStart(); assertFalse(h.state.on); assertEquals("STOPPED", h.state.why); assertEquals("false", lock); assertFalse(w.home); assertNull("and it can be turned on again", h.turnOn()); next().atStart(); assertTrue(next().state.on) }

    // ---- which app is open ----
    @Test fun whichAppIsOpen() { assertEquals("org.example.game", a.root.openApp())
        assertEquals("com.retroarch.aarch64", Root.focused("  mCurrentFocus=null\n  mFocusedApp=ActivityRecord{9f1 u0 com.retroarch.aarch64/com.retroarch.browser.retroactivity.RetroActivityFuture t88}")); assertEquals("app.hearth.home", Root.focused("  mCurrentFocus=Window{7a u0 app.hearth.home/app.hearth.home.MainActivity}\n"))
        assertNull(Root.focused("  mFocusedApp=null\n  mCurrentFocus=Window{1 u0 NotificationShade}")); assertNull(Root.focused("")); assertNull(Root { _, _ -> null }.openApp()) }

    /** Its task too: by that number exactly the same window comes back. */
    @Test fun whichTaskIsOpen() { assertEquals(Open("org.example.game", 12), a.root.openTask()); assertEquals(Open("com.android.settings", 9), Root.task("  mFocusedApp=null\n  mCurrentFocus=null\n  mFocusedApp=ActivityRecord{ded65e6 u0 com.android.settings/.homepage.SettingsHomepageActivity t9}")); assertEquals("without a number", Open("app.hearth.home", null), Root.task("  mCurrentFocus=Window{7a u0 app.hearth.home/app.hearth.home.MainActivity}")); assertNull(Root.task("")) }

    // ---- one root session ----
    @Test fun oneSessionForAll() { var opened = 0; val s = Su { opened++; ProcessBuilder("sh").start() }; assertEquals("a", s.run("echo a", 5)!!.text.trim()); assertEquals(3, s.run("(exit 3)", 5)!!.code); assertEquals("x y", s.run("printf 'x y'", 5)!!.text.trim()); assertEquals(1, opened)
        assertNull("too slow", s.run("sleep 9", 1)); assertEquals("b", s.run("echo b", 5)!!.text.trim()); assertEquals("a new one after that", 2, opened); assertNull(Su { ProcessBuilder("false").start() }.run("echo a", 3)); assertNull(Su { throw java.io.IOException("no su") }.run("echo a", 3)) }

    // ---- the log ----
    @Test fun theLogStaysShort() { val l = Log(File(a.dir, "l.txt")) { w.now }; repeat(400) { l.add("line $it") }; assertEquals(Log.MOST, l.text().lines().size); assertTrue(Log(File(a.dir, "l.txt")).text().endsWith("line 399")) }
}
