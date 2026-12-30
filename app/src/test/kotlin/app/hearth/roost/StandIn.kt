package app.hearth.roost

import app.hearth.roost.guard.*
import java.io.File

/** Android's commands, played by a small folder of scripts: the real watcher and the real templates run against them, in a real shell. */
class StandIn(val dir: File) {
    private val bin = File(dir, "bin").apply { mkdirs() }
    val calls = File(dir, "calls").apply { writeText("") }
    /** While one of these is there: Android refuses to block, or to free; there is no root at all. */
    val noBlock = File(dir, "noBlock"); val noFree = File(dir, "noFree"); val noRoot = File(dir, "noRoot"); val noLock = File(dir, "noLock")
    val lock = File(dir, "lockDisabled").apply { writeText("false") }; val open = File(dir, "open").apply { writeText("org.example.game") }
    private val started = ArrayList<Process>()
    /** Roost's process as Android names it, and whether it was force-stopped. */
    val pid = File(dir, "pid"); val stopped = File(dir, "stopped").apply { writeText("false") }
    init {
        fun script(n: String, t: String) = File(bin, n).apply { writeText("#!/bin/sh\n$t\n"); setExecutable(true) }
        script("cmd", "echo \"cmd \$@\" >> $calls\ncase \"\$*\" in *none) [ -f $noFree ] && exit 1;; *) [ -f $noBlock ] && exit 1;; esac\nexit 0")
        script("id", "[ -f $noRoot ] && { echo 'uid=10123(u0_a123)'; exit 0; }\necho 'uid=0(root) gid=0(root)'")
        script("locksettings", "echo \"locksettings \$@\" >> $calls\n[ -f $noRoot ] && exit 1\ncase \"\$1\" in get-disabled) cat $lock;; set-disabled) [ -f $noLock ] || echo \$2 > $lock; echo \"Lock screen disabled set to \$2\";; esac")
        script("pm", "echo \"pm \$@\" >> $calls")
        script("pidof", "cat $pid 2>/dev/null")
        script("dumpsys", "[ \"\$1\" = package ] && { echo \"    User 0: installed=true stopped=\$(cat $stopped) notLaunched=false\"; exit 0; }\necho \"  mCurrentFocus=Window{1 u0 NotificationShade}\"\necho \"  mFocusedApp=ActivityRecord{42 u0 \$(cat $open)/.Main t12}\"")
        script("am", "echo \"am \$@\" >> $calls")
    }
    private fun sh(vararg c: String) = ProcessBuilder(*c).apply { environment()["PATH"] = bin.path + ":" + environment()["PATH"] }
    val shell = Su { sh("sh").start().also { started += it } }
    val root = Root(shell)
    /** A process that stands for Roost's own. */
    fun other(): Process = sh("sleep", "300").start().also { started += it }
    fun said(what: String) = calls.readLines().count { it == what }
    val blocks get() = said(Watcher.BLOCK); val frees get() = said(Watcher.FREE)
    /** The running watchers of this folder, from the computer's own list. */
    fun watchers(): List<Long> = running("roost-watch")
    private fun running(what: String): List<Long> = File("/proc").listFiles().orEmpty().mapNotNull { p -> p.name.toLongOrNull()?.takeIf { runCatching { File(p, "cmdline").readText().split('\u0000').let { c -> c.getOrNull(0)?.endsWith("sh") == true && what in c && dir.path + "/guard" in c } && "State:\tZ" !in File(p, "status").readText() }.getOrDefault(false) } }
    /** The running helpers of this folder. */
    fun helpers(): List<Long> = running("roost-stay")
    fun gone() { started.forEach { it.destroyForcibly() }; (watchers() + helpers()).forEach { ProcessBuilder("kill", "-KILL", "$it").start().waitFor() }; dir.deleteRecursively() }
}
fun waitUntil(what: String, ms: Long = 12_000, f: () -> Boolean) { val end = System.currentTimeMillis() + ms; while (System.currentTimeMillis() < end) { if (f()) return; Thread.sleep(50) }; throw AssertionError("still waiting: $what") }

/** Android, as the tests want it. */
class PlayWorld : World {
    var now = 1_800_000_000_000L; var pin = false; var running = 3_600_000L; var over = true; var listening = false; var left = emptyList<Long>(); val told = ArrayList<Pair<String, String>>()
    override fun now() = now
    override fun secure() = pin
    override fun overlay() = over
    override fun tell(title: String, text: String) { told += title to text }
    override fun listen(on: Boolean) { listening = on }
    override fun exits() = left
    /** Whether Home is kept still; and whether Roost may switch that. */
    var home = false; var mayHome = true
    override fun homeKey(on: Boolean): Boolean { if (mayHome) home = on; return mayHome }
    override fun running() = running
}
/** Its number: Android's Java has no word for it, the computer's does. */
val Process.number: Int get() = Regex("pid=(\\d+)").find(toString())!!.groupValues[1].toInt()
