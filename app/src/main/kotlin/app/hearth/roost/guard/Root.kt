package app.hearth.roost.guard

import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/** What came out of a command. */
class Out(val code: Int, val text: String)

/** The app that is open, and its task when Android names it. */
data class Open(val app: String, val task: Int?)

/** Runs one command as root and waits for it. Null: there was no answer in time, or no root at all. The tests put a stand-in in here. */
fun interface Shell { fun run(cmd: String, timeoutSec: Long): Out? }

/**
 * Magisk's su: one session that stays open, so Magisk asks and reports once and not for every command. When it ends, or a command takes too
 * long, the next command opens a new one. [open] starts the session; the tests put a shell without root in there.
 */
class Su(private val open: () -> Process) : Shell {
    private class Session(val p: Process) {
        val lines = LinkedBlockingQueue<String>()
        init {
            Thread { runCatching { p.inputStream.bufferedReader().forEachLine { lines += it } }; lines += END }.apply { isDaemon = true; name = "RoostRoot" }.start()
            Thread { runCatching { val b = ByteArray(4096); while (p.errorStream.read(b) >= 0) { /* nobody reads it, but it must not fill up */ } } }.apply { isDaemon = true; name = "RoostRootErrors" }.start()
        }
    }
    private var session: Session? = null; private var n = 0

    @Synchronized override fun run(cmd: String, timeoutSec: Long): Out? {
        val s = session?.takeIf { it.p.isAlive } ?: runCatching { Session(open()) }.getOrNull()?.also { session = it } ?: return null
        val mark = "roost-" + (++n)
        val sent = runCatching { s.p.outputStream.apply { write("{\n$cmd\n} < /dev/null\nr=$?\necho \"\"\necho \"$mark \$r\"\n".toByteArray()); flush() } }.isSuccess
        val out = ArrayList<String>(); val end = System.nanoTime() + timeoutSec * 1_000_000_000L
        while (sent) {
            val l = s.lines.poll((end - System.nanoTime()).coerceAtLeast(0), TimeUnit.NANOSECONDS) ?: break
            if (l == END) break
            if (l.startsWith("$mark ")) return Out(l.substringAfter(' ').toIntOrNull() ?: -1, out.joinToString("\n"))
            out += l
        }
        s.p.destroyForcibly(); session = null; return null
    }
    private companion object { const val END = "\u0000end" }
}

/**
 * Everything Roost does as root. As in Hearth, only the fixed templates below ever run. The only parts that change are Roost's own process
 * number, its own folder and a counter, each checked first. Nothing Hearth, a game, a setting or the internet says ever reaches the shell.
 */
class Root(private val shell: Shell) {
    /** Asks for root. Magisk shows its own question the first time, so [patient] waits for an answer. */
    fun check(patient: Boolean = false): Boolean = shell.run(CHECK, if (patient) 45 else 5)?.let { it.code == 0 && it.text.contains("uid=0") } == true

    /** The short question while Roost is locked: is root still there? */
    fun there(): Boolean = shell.run(CHECK, 2)?.let { it.code == 0 && it.text.contains("uid=0") } == true

    /** Whether Android's own lockscreen is turned off, or null when it doesn't say. */
    fun lockDisabled(): Boolean? = shell.run(LOCK_STATE, 8)?.takeIf { it.code == 0 }?.text?.trim()?.let { when (it) { "true" -> true; "false" -> false; else -> null } }
    /** Turns it off or on, and looks whether that is how it is now. */
    fun setLockDisabled(off: Boolean): Boolean { shell.run(if (off) LOCK_OFF else LOCK_ON, 8); return lockDisabled() == off }

    /** Which app is open: the package of the window Android calls focused, also right after the screen went off. Null when it can't be told. */
    fun openApp(): String? = shell.run(OPEN_APP, 4)?.takeIf { it.code == 0 }?.text?.let(::focused)

    /** The same with the number of its task, by which exactly that window comes back. */
    fun openTask(): Open? = shell.run(OPEN_APP, 4)?.takeIf { it.code == 0 }?.text?.let(::task)

    /** The same, but never Roost's own lockscreen: that says nothing about what was open before it. */
    fun openBefore(): Open? = shell.run(OPEN_APP, 4)?.takeIf { it.code == 0 }?.text?.takeIf { !isLock(it) }?.let(::task)

    /** Where the buttons go. [Focus.LOCK] and [Focus.NOWHERE] are wrong once the lockscreen is gone. */
    fun focus(): Focus? = shell.run(OPEN_APP, 4)?.takeIf { it.code == 0 }?.text?.let(::where)
    enum class Focus { LOCK, NOWHERE, APP }

    /** Why the screen went off the last time, in Android's own word such as "power_button" or "timeout". Null when it doesn't say clearly. */
    fun sleepReason(): String? = shell.run(SLEEP_REASON, 2)?.takeIf { it.code == 0 }?.text?.let(::reason)

    /** Brings Roost's lockscreen to the front where Android didn't let the app itself do it. */
    fun toFront(app: String): Boolean = APP.matches(app) && shell.run("am start --user current -n $app/app.hearth.roost.LockActivity", 5)?.let { it.code == 0 && !it.text.contains("Error") } == true

    /** Starts the watcher, which blocks and frees again by itself. See [Watcher]. */
    fun watch(dir: String, pid: Int, session: Int): Boolean = DIR.matches(dir) && !dir.contains("..") && pid > 1 && session > 0 && shell.run(Watcher.start(dir, pid, session), 5)?.code == 0
    /** Frees Home, the recent apps and the notifications, without the watcher. */
    fun free(): Boolean = shell.run(Watcher.FREE, 8)?.code == 0

    /** Lets Roost switch its own accessibility service on and off, see [app.hearth.roost.HomeKeyService]. Android keeps that until Roost is removed. */
    fun mayTurnService(app: String): Boolean = APP.matches(app) && shell.run("pm grant $app android.permission.WRITE_SECURE_SETTINGS", 8)?.code == 0
    /** Starts the helper, see [Helper]. */
    fun stay(dir: String, app: String, number: Int, before: String, pid: Int): Boolean = DIR.matches(dir) && !dir.contains("..") && APP.matches(app) && number > 0 && pid > 1 && (before == "on" || before == "off") && shell.run(Helper.start(dir, app, number, before, pid), 5)?.code == 0

    companion object {
        const val CHECK = "id"
        const val LOCK_STATE = "locksettings get-disabled"
        const val LOCK_OFF = "locksettings set-disabled true"
        const val LOCK_ON = "locksettings set-disabled false"
        const val OPEN_APP = "dumpsys window displays | grep -E 'mFocusedApp=|mCurrentFocus='"
        /** Android 13 and newer call it mLastGlobalSleepReason, Android 12 mLastSleepReason. */
        const val SLEEP_REASON = "dumpsys power | grep -E 'mLast(Global)?SleepReason='"
        private val REASON = Regex("mLast(?:Global)?SleepReason=(\\S*)"); private val WORD = Regex("[a-z][a-z_]{0,39}")
        /** One clear word, or null: also when Android names two different ones, or only a number. */
        fun reason(dump: String): String? = REASON.findAll(dump).map { it.groupValues[1] }.toSet().singleOrNull()?.takeIf(WORD::matches)
        private val APP = Regex("app\\.hearth\\.roost(\\.debug)?")
        private val DIR = Regex("/[A-Za-z0-9._/-]{1,180}")
        private val PKG = Regex("u\\d+ ([A-Za-z][A-Za-z0-9_]*(?:\\.[A-Za-z0-9_]+)+)/")
        fun where(dump: String): Focus { val l = dump.lines().filter { "mCurrentFocus=" in it }; return if (l.any { "LockActivity" in it }) Focus.LOCK else if (l.none { "Window{" in it }) Focus.NOWHERE else Focus.APP }
        private val LOCK = Regex("app\\.hearth\\.roost(\\.debug)?/(app\\.hearth\\.roost)?\\.LockActivity\\b")
        /** Whether the app that counts in [focused] is Roost's lockscreen. */
        fun isLock(dump: String): Boolean = named(dump).lastOrNull { PKG.containsMatchIn(it) }?.let(LOCK::containsMatchIn) == true
        private val TASK = Regex(" t(\\d+)\\b")
        fun task(dump: String): Open? { val app = focused(dump) ?: return null; return Open(app, dump.lines().lastOrNull { "mFocusedApp=" in it && " $app/" in it }?.let { TASK.find(it) }?.groupValues?.get(1)?.toIntOrNull()) }
        private fun named(dump: String): List<String> { val l = dump.lines(); return l.filter { "mFocusedApp=" in it }.ifEmpty { l.filter { "mCurrentFocus=" in it } } }
        /** The app in "mFocusedApp=ActivityRecord{… u0 org.example/.Main t12}". With several screens the last one with an app counts. */
        fun focused(dump: String): String? = named(dump).mapNotNull { PKG.find(it)?.groupValues?.get(1) }.lastOrNull()
    }
}
