package app.hearth.roost

import android.app.ActivityManager
import android.app.Application
import android.app.ApplicationExitInfo
import android.content.Intent
import android.os.Handler
import android.os.Looper
import app.hearth.roost.guard.*
import app.hearth.roost.ui.App
import java.io.File
import java.util.concurrent.Executors

/** Roost as one process: the guard, the lockscreen and the settings live here, whichever of its windows is open. */
class RoostApp : Application() {
    lateinit var device: AndroidDevice; private set
    lateinit var log: Log; private set
    lateinit var guard: Guard; private set
    lateinit var combination: Combination; private set
    lateinit var locker: Locker; private set
    lateinit var app: App; private set
    val main = Handler(Looper.getMainLooper())
    /** Everything that asks for root, one after the other, and never on the main thread. */
    val worker = Executors.newSingleThreadExecutor { Thread(it, "RoostGuard").apply { isDaemon = true } }
    private val beats = Executors.newSingleThreadExecutor { Thread(it, "RoostBeat").apply { isDaemon = true } }
    /** Root's session. The tests on a real Android put their own in here before anything starts. */
    val shell: Shell get() = given ?: Su().also { given = it }

    override fun onCreate() {
        super.onCreate(); val dir = File(filesDir, "guard")
        log = Log(File(filesDir, "log.txt")); device = AndroidDevice(this); val root = Root { c, t -> shell.run(c, t) }
        combination = Combination(File(filesDir, "combination.json"))
        guard = Guard(File(filesDir, "guard.json"), root, Blocker(dir, root, log, { android.os.Process.myPid() }, beats = beats), AndroidWorld(this), log)
        Crash.watch(this); locker = Locker(this)
        app = App(device, Store(filesDir), filesDir, locker)
        guard.changed = { main.post { locker.guardChanged() } }
        worker.execute { guard.atStart(); if (guard.state.on) main.post { LockService.start(this); locker.warm() } }
        app.link.ask(this)
    }
    /** [given] and [running]: the tests on a real Android put their own in here. */
    companion object { @Volatile var given: Shell? = null; @Volatile var running: Long? = null }
}

/** Android, for the guard. */
class AndroidWorld(private val app: RoostApp) : World {
    override fun now() = System.currentTimeMillis()
    override fun secure() = app.device.hasPin()
    override fun overlay() = app.device.hasOverlay()
    override fun tell(title: String, text: String) = Notes.tell(app, title, text)
    override fun listen(on: Boolean) { app.main.post { if (on) LockService.start(app) else app.stopService(Intent(app, LockService::class.java)) } }
    override fun running() = RoostApp.running ?: android.os.SystemClock.elapsedRealtime()
    override fun exits(): List<Long> = runCatching { app.getSystemService(ActivityManager::class.java).getHistoricalProcessExitReasons(null, 0, 12).filter { it.reason == ApplicationExitInfo.REASON_CRASH || it.reason == ApplicationExitInfo.REASON_CRASH_NATIVE || it.reason == ApplicationExitInfo.REASON_ANR }.map { it.timestamp } }.getOrDefault(emptyList())
}

/** Notes a crash for the guard, and keeps the report for the next start. Nothing is ever sent by itself. */
object Crash {
    private fun file(app: Application) = File(app.filesDir, "crash.txt")
    fun watch(app: RoostApp) {
        val was = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            runCatching { app.guard.crashed() }
            runCatching { app.log.add("Crashed: ${e.javaClass.simpleName}"); file(app).writeText("Roost ${BuildConfig.VERSION_NAME}, Android ${android.os.Build.VERSION.RELEASE}, ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}\n\n" + android.util.Log.getStackTraceString(e)) }
            was?.uncaughtException(t, e)
        }
    }
    /** The report, once. */
    fun take(app: Application): String? = file(app).takeIf { it.isFile }?.let { f -> runCatching { f.readText() }.getOrNull().also { f.delete() } }
}
