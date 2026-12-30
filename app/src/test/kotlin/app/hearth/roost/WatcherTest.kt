package app.hearth.roost

import app.hearth.roost.guard.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** Nobody gets locked out: the real watcher in a real shell, killed, stopped and left alone in every way. */
class WatcherTest {
    private val a = StandIn(Files.createTempDirectory("roost").toFile()); private val dir = File(a.dir, "guard"); private val me = a.other()
    private val log = Log(File(a.dir, "log.txt")); private val b = Blocker(dir, a.root, log, { me.number })
    @Volatile private var alive = true
    /** Roost's main thread, giving its sign of life. */
    private fun living() = Thread { while (alive) { b.beat(); Thread.sleep(300) } }.apply { isDaemon = true; start() }
    @After fun away() { alive = false; a.gone() }
    private fun signal(s: String, pid: Long) = assertEquals(0, ProcessBuilder("kill", "-$s", "$pid").start().waitFor())

    @Test fun blocksAndFreesAtOnceWhenRoostUnlocks() { living(); assertTrue(b.block()); assertEquals(1, a.blocks); assertEquals(0, a.frees)
        val t = System.currentTimeMillis(); assertTrue(b.free()); assertTrue("at once", a.frees >= 1 && System.currentTimeMillis() - t < 2600); waitUntil("the watcher ends") { a.watchers().isEmpty() }; assertEquals("and again by the watcher", 2, a.frees); assertFalse(b.blocked) }
    @Test fun staysBlockedWhileRoostLives() { living(); assertTrue(b.block()); Thread.sleep(8000); assertEquals(0, a.frees); assertNull(b.look()); assertTrue(b.blocked); assertEquals(1, a.watchers().size); b.free() }
    @Test fun freesWhenRoostCrashes() { living(); assertTrue(b.block()); me.destroyForcibly().waitFor(); waitUntil("freed", 3000) { a.frees == 1 }; waitUntil("said") { File(dir, "freed").readText().contains("gone") } }
    @Test fun freesWhenRoostHangs() { living(); assertTrue(b.block()); alive = false; waitUntil("freed", 9000) { a.frees == 1 }; waitUntil("said") { File(dir, "freed").readText().contains("hanging") }; assertEquals("and Roost knows, should it wake up again", "hanging", b.look()); assertFalse(b.blocked) }
    /** Asleep, neither Roost nor its watcher runs. However long that takes, it is no hanging. */
    @Test fun sleepIsNoHanging() { living(); assertTrue(b.block()); val w = a.watchers().single(); alive = false; Thread.sleep(300); signal("STOP", w); Thread.sleep(9000); alive = true; signal("CONT", w); living(); Thread.sleep(3000); assertEquals(0, a.frees); assertNull(b.look()); assertTrue(b.blocked); b.free() }
    /** Its picture may lie over the whole screen: a Roost that hangs is ended, and the next one knows it. */
    @Test fun endsARoostThatHangs() { living(); assertTrue(b.block()); alive = false; waitUntil("freed", 9000) { a.frees == 1 }; waitUntil("ended") { !me.isAlive }; waitUntil("noted") { File(dir, "freed").readText().contains("hanging") }; val next = Blocker(dir, a.root, log, { 4242424 }); assertTrue(next.wasEnded()); assertFalse("once", next.wasEnded()); assertFalse("not after an ordinary end", Blocker(File(a.dir, "other"), a.root, log, { 1 }).wasEnded()) }
    @Test fun nobodyElseIsEnded() { living(); assertTrue(b.block()); assertTrue(b.free()); Thread.sleep(1500); assertTrue(me.isAlive) }
    @Test fun freesWhenItIsEnded() { living(); assertTrue(b.block()); signal("TERM", a.watchers().single()); waitUntil("freed", 4000) { a.frees == 1 }; waitUntil("noticed") { b.look() == "ended" } }
    /** Killed so hard that it can do nothing any more: then Roost frees everything itself. */
    @Test fun roostFreesWhenTheWatcherWasKilled() { living(); assertTrue(b.block()); signal("KILL", a.watchers().single()); assertEquals(0, a.frees); var why: String? = null; for (i in 1..12) { why = b.look(); if (why != null) break; Thread.sleep(200) }; assertEquals("watcher", why); assertTrue(a.frees >= 1); assertFalse(b.blocked) }
    /** Root is gone in the middle: the watcher has its own and still frees. */
    @Test fun freesWithoutRoot() { val broken = object : Shell { var on = true; override fun run(cmd: String, timeoutSec: Long) = if (on) a.shell.run(cmd, timeoutSec) else null }
        val c = Blocker(dir, Root(broken), log, { me.number }); Thread { while (alive) { c.beat(); Thread.sleep(300) } }.apply { isDaemon = true; start() }
        assertTrue(c.block()); broken.on = false; assertTrue("the watcher did it", c.free()); assertEquals(1, a.frees) }
    /** Android is still busy: the watcher tries until it works. */
    @Test fun triesUntilItIsFree() { living(); assertTrue(b.block()); a.noFree.writeText(""); me.destroyForcibly().waitFor(); waitUntil("tried") { a.frees >= 3 }; assertEquals("", File(dir, "freed").readText().trim()); a.noFree.delete(); waitUntil("freed") { File(dir, "freed").readText().contains("gone") } }
    @Test fun roostUninstalledFrees() { living(); assertTrue(b.block()); alive = false; Thread.sleep(400); dir.deleteRecursively(); waitUntil("freed", 9000) { a.frees >= 1 } }

    // ---- nothing is blocked where it isn't sure ----
    @Test fun blocksNothingWhenAndroidRefuses() { a.noBlock.writeText(""); living(); assertFalse(b.block()); assertFalse(b.blocked); assertTrue("freed all the same", a.frees >= 1) }
    @Test fun blocksNothingWithoutRoot() { val c = Blocker(dir, Root { _, _ -> null }, log, { me.number }); assertFalse(c.block()); assertFalse(c.blocked); assertEquals(0, a.blocks) }
    @Test fun blocksNothingWithoutAWatcher() { val c = Blocker(dir, Root { cmd, t -> if ("roost-watch" in cmd) Out(0, "") else a.shell.run(cmd, t) }, log, { me.number }); assertFalse(c.block()); assertFalse(c.blocked); assertEquals(0, a.blocks) }
    @Test fun oneAfterTheOther() { living(); repeat(3) { assertTrue(b.block()); assertTrue(b.free()) }; waitUntil("no watcher is left") { a.watchers().isEmpty() }; assertEquals(3, a.blocks); assertEquals("free comes last", Watcher.FREE, a.calls.readLines().last { it.startsWith("cmd ") }) }

    /** What the watcher runs is what stands in the code: the only parts that change are a folder and two numbers, and they are checked. */
    @Test fun onlyFixedCommands() { val seen = ArrayList<String>(); val r = Root { c, _ -> seen += c; Out(0, "uid=0") }
        assertFalse(r.watch("/data/x; reboot", 5, 5)); assertFalse(r.watch("/data/../etc", 5, 5)); assertFalse(r.watch("/data/x' y", 5, 5)); assertFalse(r.watch("/data/x", 1, 5)); assertFalse(r.toFront("org.example; reboot")); assertTrue(seen.isEmpty())
        r.watch("/data/user/0/app.hearth.roost/files/guard", 4321, 77); assertEquals(Watcher.start("/data/user/0/app.hearth.roost/files/guard", 4321, 77), seen.single()); assertFalse("'" in Watcher.SCRIPT)
        r.check(); r.lockDisabled(); r.setLockDisabled(true); r.setLockDisabled(false); r.openApp(); r.free(); r.toFront("app.hearth.roost"); r.there(); r.mayTurnService("app.hearth.roost"); r.stay("/data/user/0/app.hearth.roost/files/guard", "app.hearth.roost", 7, "on", 4321)
        assertFalse(r.mayTurnService("org.example; reboot")); assertFalse(r.stay("/data/x y", "app.hearth.roost", 7, "on", 5)); assertFalse(r.stay("/data/x", "org.example", 7, "on", 5)); assertFalse(r.stay("/data/x", "app.hearth.roost", 7, "on; reboot", 5)); assertFalse("'" in Helper.SCRIPT)
        val known = setOf(Root.CHECK, Root.LOCK_STATE, Root.LOCK_OFF, Root.LOCK_ON, Root.OPEN_APP, Watcher.FREE, "am start --user current -n app.hearth.roost/app.hearth.roost.LockActivity", "pm grant app.hearth.roost android.permission.WRITE_SECURE_SETTINGS", Helper.start("/data/user/0/app.hearth.roost/files/guard", "app.hearth.roost", 7, "on", 4321)); assertEquals(known, seen.drop(1).toSet())
        assertFalse("the power menu always works", Watcher.BLOCK.contains("global") || Watcher.BLOCK.contains("power")) }

    // ---- the helper, in a real shell ----
    private val pkg = "app.hearth.roost"; private val start = "am start-foreground-service --user current -n $pkg/app.hearth.roost.LockService"
    /** A helper that looks every second. */
    private fun helper(pid: Int, before: String = "on", number: Int = 7) { dir.mkdirs(); File(dir, "stay").writeText("$number\n"); listOf("last", "gaveup").forEach { File(dir, it).let { f -> if (!f.isFile) f.writeText("") } }; assertEquals(0, a.shell.run(Helper.start(dir.path, pkg, number, before, pid, 1), 5)!!.code); waitUntil("it runs") { a.helpers().isNotEmpty() } }
    private fun stopRoost() { me.destroyForcibly().waitFor(); a.pid.delete(); a.stopped.writeText("true") }

    @Test fun startsRoostAgainAfterAForceStop() { a.pid.writeText("${me.number}"); helper(me.number); Thread.sleep(3000); assertEquals("it leaves a running Roost alone", 0, a.said(start)); stopRoost(); waitUntil("started again", 6000) { a.said(start) == 1 }; val next = a.other(); a.pid.writeText("${next.number}"); a.stopped.writeText("false"); Thread.sleep(3000); assertEquals("once", 1, a.said(start)); assertEquals(1, a.helpers().size); assertEquals("", File(dir, "gaveup").readText()) }
    /** "Force stop", done twice, always is a way out: Android's own lockscreen is back, and nothing starts Roost any more. */
    @Test fun twiceIsAWayOut() { a.lock.writeText("true"); a.pid.writeText("${me.number}"); helper(me.number); stopRoost(); waitUntil("started again", 6000) { a.said(start) == 1 }; waitUntil("it gives up", 8000) { File(dir, "gaveup").readText().trim() == "7" }; waitUntil("it ends") { a.helpers().isEmpty() }; assertEquals("false", a.lock.readText().trim()); assertEquals(1, a.said(start)); assertTrue("it says so", a.calls.readLines().any { it.startsWith("cmd notification post") }) }
    @Test fun twiceButFarApart() { File(dir.apply { mkdirs() }, "last").writeText("${File("/proc/uptime").readText().substringBefore('.').toLong() - 400}"); stopRoost(); helper(me.number); waitUntil("started again", 6000) { a.said(start) == 1 }; assertEquals("", File(dir, "gaveup").readText()) }
    /** After a restart the device counts its seconds anew: a time from before never counts. */
    @Test fun aTimeFromBeforeTheRestart() { File(dir.apply { mkdirs() }, "last").writeText("999999999"); stopRoost(); helper(me.number); waitUntil("started again", 6000) { a.said(start) == 1 } }
    /** Killed, crashed or out of memory: Android starts it again by itself, the helper keeps out of it. */
    @Test fun anOrdinaryEndIsAndroidsMatter() { a.pid.writeText("${me.number}"); helper(me.number); me.destroyForcibly().waitFor(); a.pid.delete(); Thread.sleep(4000); assertEquals(0, a.said(start)); assertEquals(1, a.helpers().size) }
    @Test fun theHelperEnds() { a.pid.writeText("${me.number}"); helper(me.number); File(dir, "stay").writeText("8\n"); waitUntil("a newer one took its place", 4000) { a.helpers().isEmpty() }; helper(me.number); File(dir, "stay").delete(); waitUntil("Roost is off", 4000) { a.helpers().isEmpty() }; assertEquals("Roost puts it back itself", 0, a.said(Root.LOCK_ON)) }
    /** Roost was removed from the device: nobody else could bring Android's lockscreen back. */
    @Test fun roostWasRemoved() { a.lock.writeText("true"); helper(me.number); dir.deleteRecursively(); waitUntil("it ends", 5000) { a.helpers().isEmpty() }; assertEquals("false", a.lock.readText().trim()) }
    @Test fun removedButItWasOffBefore() { a.lock.writeText("true"); helper(me.number, "off"); dir.deleteRecursively(); waitUntil("it ends", 5000) { a.helpers().isEmpty() }; assertEquals("true", a.lock.readText().trim()) }

    // ---- the Home button ----
    @Test fun homeIsSwallowedOnlyWhileLocked() { val home = android.view.KeyEvent.KEYCODE_HOME; val held = HashSet<Int>(); fun k(code: Int, down: Boolean, locked: Boolean, first: Boolean = true) = HomeKeyService.swallow(held, code, down, first, locked)
        assertTrue(k(home, true, true)); assertTrue(k(home, true, true, false)); assertTrue(k(home, false, true)); assertFalse(k(home, true, false)); assertFalse(k(home, false, false))
        assertTrue(k(home, true, true)); assertTrue("unlocked in between: Android never sees half a press", k(home, false, false)); assertFalse(k(home, true, false)); assertFalse("locked in between: the release belongs to Android", k(home, false, true))
        listOf(android.view.KeyEvent.KEYCODE_BUTTON_A, android.view.KeyEvent.KEYCODE_POWER, android.view.KeyEvent.KEYCODE_VOLUME_UP, android.view.KeyEvent.KEYCODE_BACK).forEach { assertFalse("everything else goes on", k(it, true, true)); assertFalse(k(it, false, true)) } }
    @Test fun otherServicesStayOn() { val own = "app.hearth.roost/app.hearth.roost.HomeKeyService"; val two = "org.one/.Reader:org.two/org.two.Keys"
        assertEquals("$two:$own", HomeKeyService.list(two, own, true)); assertEquals("$two:$own", HomeKeyService.list("$two:$own", own, true)); assertEquals(two, HomeKeyService.list("$two:$own", own, false)); assertEquals("org.one/.Reader:org.two/x", HomeKeyService.list("org.one/.Reader:app.hearth.roost/.HomeKeyService:org.two/x", own, false)); assertEquals(own, HomeKeyService.list(null, own, true)); assertEquals("", HomeKeyService.list(own, own, false)); assertEquals(two, HomeKeyService.list(two, own, false)) }
}
