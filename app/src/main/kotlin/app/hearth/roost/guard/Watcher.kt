package app.hearth.roost.guard

import java.io.File
import java.util.concurrent.Executor

/**
 * The small watcher outside Roost's own process. It is a shell of its own, started as root. It alone blocks Home, the recent apps and the
 * pulled-down notifications, and it frees them again as soon as Roost says so, is gone, or hasn't given a sign of life for four rounds.
 *
 * A Roost that hangs is also ended: its picture over the screen goes with it. The process is only ended while it still is the one it began with.
 *
 * It counts its own rounds and never looks at a clock: while the device sleeps it sleeps too, so that time can't count as hanging. After a
 * restart there is nothing to free, because Android keeps these three only while it runs.
 *
 * In Roost's folder: `beat` ("session number", the sign of life, "session done" at the end), `pulse` (the watcher's own rounds) and `freed` (why it
 * let go). Roost makes the last two itself, so that it may read and empty them.
 */
object Watcher {
    /** What is blocked. The power menu is not among them, and never will be. */
    const val BLOCK = "cmd statusbar send-disable-flag home recents statusbar-expansion"
    const val FREE = "cmd statusbar send-disable-flag none"
    /** Rounds of a second without a sign of life: with the round it began in, everything is free within five seconds. */
    const val ROUNDS = 4

    /** $1 Roost's folder, $2 its process, $3 the session. Nothing in here changes from one device to the next. */
    const val SCRIPT = "D=\$1; P=\$2; S=\$3; " +
        "free() { trap \"\" TERM HUP INT; n=0; until $FREE; do n=\$((n+1)); [ \$n -ge 30 ] && break; sleep 1; done; echo \"\$S \$1\" > \$D/freed; exit 0; }; " +
        "trap \"free ended\" TERM HUP INT; " +
        "$BLOCK || free refused; " +
        "C=\$(tr -d \"\\000\" < /proc/\$P/cmdline); last=; miss=0; i=0; " +
        "while :; do i=\$((i+1)); echo \"\$S \$i\" > \$D/pulse; " +
        "[ -d /proc/\$P ] || free gone; [ -f \$D/pulse ] || free gone; " +
        "b=; read -r b < \$D/beat; " +
        "[ \"\$b\" = \"\$S done\" ] && free done; " +
        "if [ \"\$b\" = \"\$last\" ]; then miss=\$((miss+1)); else miss=0; last=\$b; fi; " +
        "[ \$miss -ge $ROUNDS ] && { [ -n \"\$C\" ] && [ \"\$(tr -d \"\\000\" < /proc/\$P/cmdline)\" = \"\$C\" ] && kill -9 \$P; free hanging; }; " +
        "sleep 1; done"

    /** Starts it on its own, so that it doesn't end with the one who started it. */
    fun start(dir: String, pid: Int, session: Int) = "setsid sh -c '$SCRIPT' roost-watch $dir $pid $session > /dev/null 2>&1 < /dev/null &"
}

/** Blocks and frees, from Roost's side. Everything here may take a moment and belongs on [Guard]'s own thread. */
class Blocker(private val dir: File, private val root: Root, private val log: Log, private val pid: () -> Int, private val sleep: (Long) -> Unit = Thread::sleep, private val beats: Executor = Executor { it.run() }) {
    private val beat = File(dir, "beat"); private val pulse = File(dir, "pulse"); private val freed = File(dir, "freed")
    @Volatile var session = 0; private set
    @Volatile var blocked = false; private set
    private var n = 0L; private var lastPulse = ""; private var still = 0

    private fun read(f: File) = runCatching { f.readText().trim() }.getOrDefault("")
    private fun of(f: File) = read(f).let { t -> val i = t.indexOf(' '); if (i > 0 && t.substring(0, i) == "$session") t.substring(i + 1) else "" }
    /** Written in place, never renamed: the watcher may be reading it. */
    private fun sign(what: String) { runCatching { beat.writeText("$session $what\n") } }

    /** Blocks. False: nothing is blocked, and Roost has to come back to the front instead. */
    @Synchronized fun block(): Boolean {
        if (blocked) return true
        // an older watcher first has to have let go: it would free what the new one blocks
        if (session > 0 && !waitFor(4000) { of(freed).isNotEmpty() }) { log.add("Not blocked: an older watcher hasn’t ended"); return false }
        dir.mkdirs(); session = (System.nanoTime() / 1000 % 1_000_000_000).toInt().coerceAtLeast(1); n = 0; lastPulse = ""; still = 0
        runCatching { pulse.writeText(""); freed.writeText("") }; sign("0")
        if (!root.watch(dir.path, pid(), session)) { session = 0; log.add("Not blocked: the watcher didn’t start"); return false }
        blocked = true
        if (!waitFor(3000) { n++; sign("$n"); of(pulse).isNotEmpty() } || of(freed).isNotEmpty()) { val why = of(freed); free(); log.add("Not blocked: " + why.ifEmpty { "no watcher" }); return false }
        log.add("Blocked: Home, recent apps, notifications"); return true
    }
    private fun waitFor(ms: Long, ok: () -> Boolean): Boolean { var t = 0L; while (true) { if (ok()) return true; if (t >= ms) return false; sleep(100); t += 100 } }

    /** Roost's sign of life. It is asked for on the main thread, so a Roost that hangs gives none. */
    fun beat() { if (blocked) beats.execute { if (blocked) { n++; sign("$n") } } }

    /** The watcher had to end the last Roost, because it hung. True once. */
    fun wasEnded(): Boolean = session == 0 && read(freed).endsWith("hanging").also { if (it) runCatching { freed.writeText("") } }
    /**
     * Once a second: is the watcher still there? Null: all is well. Otherwise nothing is blocked any more, and this says why: the watcher let
     * go, or it was ended from outside and Roost freed everything itself.
     */
    @Synchronized fun look(): String? {
        if (!blocked) return null
        val f = of(freed); if (f.isNotEmpty()) { blocked = false; log.add("Freed by the watcher: $f"); return f }
        val p = of(pulse); if (p != lastPulse) { lastPulse = p; still = 0; return null }
        if (++still < ROUNDS_STILL) return null
        free(); log.add("The watcher was gone, so Roost freed everything itself"); return "watcher"
    }

    /** Frees at once: the watcher does it, and Roost beside it. True when one of the two said it is done. */
    @Synchronized fun free(): Boolean {
        if (!blocked) return true
        blocked = false; sign("done"); val mine = root.free()
        val done = waitFor(if (mine) 2500 else 4000) { of(freed).isNotEmpty() } || mine
        log.add(if (done) "Freed" else "Could not free: no root and no watcher"); return done
    }
    companion object { const val ROUNDS_STILL = 6 }
}
