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
        r.check(); r.lockDisabled(); r.setLockDisabled(true); r.setLockDisabled(false); r.openApp(); r.free(); r.toFront("app.hearth.roost")
        val known = setOf(Root.CHECK, Root.LOCK_STATE, Root.LOCK_OFF, Root.LOCK_ON, Root.OPEN_APP, Watcher.FREE, "am start --user current -n app.hearth.roost/app.hearth.roost.LockActivity"); assertEquals(known, seen.drop(1).toSet())
        assertFalse("the power menu always works", Watcher.BLOCK.contains("global") || Watcher.BLOCK.contains("power")) }
}
