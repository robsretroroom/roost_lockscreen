package app.hearth.roost

import android.app.ActivityManager
import android.app.ActivityOptions
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.PowerManager
import android.os.SystemClock
import android.view.InputDevice
import android.view.View
import android.view.WindowManager
import androidx.core.content.ContextCompat
import app.hearth.roost.firelight.FireGameCardSpec
import app.hearth.roost.firelight.fireGlow
import app.hearth.roost.guard.*
import app.hearth.roost.ui.LockScreen
import java.lang.ref.WeakReference

/**
 * Brings the lockscreen up when the screen goes off, keeps it in front while a combination is asked for, and takes it away. All of it runs
 * on the main thread, except what asks for root. A clock of its own checks that the lockscreen was drawn: it runs on when the main thread hangs.
 */
class Locker(private val app: RoostApp) : Keeper {
    /** One time the lockscreen is up, from the screen going off to unlocking. */
    inner class Session(val trial: Boolean, val from: WhichApp.Seen, val unlocked: () -> Unit) {
        val open get() = from.open?.app
        /** Something else came to the front meanwhile. */
        var passed = false
        /** A game was started and its app is on the way: the picture stays over everything until that app shows the same card. */
        var waiting = false
        /** When Hearth was asked, and whether the app has said that its card is there. */
        var askedAt = 0L; var shown = false
        lateinit var model: LockModel
        /** Home and the recent apps do nothing, with or without a combination. A trial never blocks anything, and Home leaves it. */
        val firm = !trial
        @Volatile var drawn = false; @Volatile var over = false
        var activity: LockActivity? = null
    }
    var session: Session? = null; private set
    private val power = app.getSystemService(PowerManager::class.java)
    private val awake = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "roost:lock").apply { setReferenceCounted(false) }
    private val clock by lazy { Handler(HandlerThread("RoostClock").apply { start() }.looper) }
    private var game: Game? = null; private var glows: Pair<Bitmap, Bitmap>? = null; private var dark = true
    private val windows = app.getSystemService(WindowManager::class.java); private var cover: View? = null
    private val curtain = Curtain(app)
    /** The last window of the lockscreen, to be sure that it is gone. */
    private var last: WeakReference<LockActivity>? = null

    // ---- the screen ----

    /** The sound comes last: by then everything that locks is on its way, and none of it waits. */
    fun screenOff() { lock(); app.offSound.went() }
    private fun lock() {
        awake.acquire(15_000)
        val s = session
        // still locked from before: begin again, with the same app behind it. What was known stays; Android could only name Roost now
        if (s != null && !s.trial && !s.over && !s.waiting) { begin(false, s.from, {}); s.activity?.shows(); return }
        s?.let { end(it) }
        app.worker.execute {
            if (!app.guard.beforeLock()) return@execute
            val open = app.which.ask(::follow)
            // the sheet takes every touch: it only comes once the watcher is there, which ends a Roost that hangs
            if (app.guard.blocker.block()) app.main.post { if (app.guard.blocker.blocked) cover() }
            app.main.post { begin(false, open, {}); up() }
        }
    }
    fun screenOn() {
        wokeAt = SystemClock.uptimeMillis()
        // however long root takes to answer: the plain sheet never stands before an awake screen for more than a moment
        app.main.postDelayed({ if (session == null) uncover() }, SHEET_MS)
        session?.takeIf { !it.trial && !it.over }?.let { check(it) }
    }

    private fun begin(trial: Boolean, from: WhichApp.Seen, unlocked: () -> Unit) {
        silent(); val old = session; val s = Session(trial, from, unlocked); old?.let { s.passed = it.passed; s.activity = it.activity; s.drawn = it.drawn; it.over = true }
        val st = app.app.s; val g = game.takeIf { st.lastGame }
        s.model = LockModel(world(s), app.combination, g, g?.let(::glow), LastGame.why(g, s.open, st.lastGame), st.wrong, st.forgottenLeft); session = s
        if (s.firm) app.worker.execute { if (!s.over) { app.guard.blocker.block(); app.main.post { if (session === s && !s.over) { HomeKeyService.hold(true); beat(s); hang(s) } else if (session?.firm != true) free() } } }
        app.log.add(if (trial) "Trying the lockscreen" else "Locked"); why(s)
    }
    /** Why X is hidden, in the log. While the second answer is on its way there is nothing to say yet. */
    private fun why(s: Session) { if (!s.from.asking) LastGame.why(s.model.game, s.open, app.app.s.lastGame)?.words?.let { app.log.add("X is hidden: $it") } }
    /** Which app was open came a moment later: the card and X follow. When the lockscreen isn't there yet, it begins with the answer. */
    private fun follow(from: WhichApp.Seen) { val s = session?.takeIf { it.from === from && !it.over } ?: return; if (from.open != null) app.log.add("Now it is known which app is open"); s.model.follows(LastGame.why(s.model.game, s.open, app.app.s.lastGame)); why(s) }
    private fun intent() = Intent(app, LockActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
    private fun up() {
        val s = session ?: return
        runCatching { app.startActivity(intent()) }
        // Android may refuse an app that isn't in front; root may always
        app.main.postDelayed({ if (session === s && !s.over && s.activity == null) app.worker.execute { if (!s.over && s.activity == null) app.guard.root.toFront(app.packageName) } }, 700)
        if (power.isInteractive) check(s)
    }
    /** Five seconds with the screen on, and it has to be drawn. */
    private fun check(s: Session) { clock.postDelayed({ if (!s.over && !s.drawn && power.isInteractive) { s.over = true; app.guard.turnOff(Off.NOT_DRAWN); app.main.post { end(s) } } }, DRAWN_MS) }
    fun drawn(a: LockActivity) { session?.takeIf { it.activity === a }?.let { it.drawn = true; if (it.firm) hang(it) }; uncover() }

    /** The picture over everything, from now until unlocking. Only while the watcher runs. */
    private fun hang(s: Session) { if (app.guard.blocker.blocked && s.drawn && !s.over && session === s) curtain.raise { LockScreen(app.app, s.model, SystemClock::uptimeMillis, mirror = true) } }

    /** A sign of life for the watcher, twice a second, and a look whether it is still there. */
    private fun beat(s: Session) {
        if (session !== s || s.over || !app.guard.blocker.blocked) return
        app.guard.blocker.beat(); n++
        if (n % 2 == 0 && !looking) { looking = true; app.worker.execute { try {
            val why = app.guard.blocker.look()
            if (why != null) app.main.post { if (!s.over) { app.log.add("Unlocked, because nothing is blocked any more: $why"); end(s) } }
            else if (!s.over && power.isInteractive && SystemClock.uptimeMillis() - wokeAt > WAKING_MS && !rootStays()) { app.log.add("Unlocked, because root is gone"); app.guard.turnOff(Off.ROOT) }
        } finally { looking = false } } }
        app.main.postDelayed({ beat(s) }, 500)
    }
    private var n = 0; @Volatile private var looking = false; @Volatile private var wokeAt = 0L
    /** One miss can be Magisk being slow: root is only gone when it still doesn't answer two seconds later. Never longer than the watcher's five seconds. */
    private fun rootStays(): Boolean { val t = SystemClock.uptimeMillis(); if (app.guard.root.there()) return true; do { Thread.sleep(300); if (app.guard.root.there()) return true } while (SystemClock.uptimeMillis() - t < 2000); return false }
    private fun free() = app.worker.execute { app.guard.blocker.free() }

    // ---- the lockscreen's window ----

    fun came(a: LockActivity): Session? { val s = session?.takeIf { !it.over } ?: return null; if (staying === a) staying = null; s.activity = a; last = WeakReference(a); return s }
    fun gone(a: LockActivity) { session?.takeIf { it.activity === a }?.let { it.activity = null } }
    /** The window is hidden for good: while a game starts, that is the game. */
    fun hidden(a: LockActivity) { if (staying === a) { gone(); return }; val s = session?.takeIf { it.activity === a && !it.over && !it.waiting } ?: return; if (s.model.covered()) opening(s) }
    /** The lockscreen's window while the game that was started isn't drawn yet: the same picture stays until it is. */
    private var staying: LockActivity? = null
    private fun gone() { val a = staying ?: return; staying = null; a.leave(); readGame(); buttons(1) }
    /** Something else is in front. */
    fun covered(a: LockActivity) {
        val s = session?.takeIf { it.activity === a && !it.over && !it.waiting } ?: return
        // falling asleep does this too, and Android can say so late, when the screen is on again: only what is still so in a moment counts
        app.main.postDelayed({ if (session === s && !s.over && s.activity === a && !a.front && s.drawn && power.isInteractive) passed(s) }, SETTLE_MS)
    }
    /**
     * The buttons go somewhere else, though Android still calls the lockscreen running: the recent apps can do that, and so does the power menu, which
     * may. Then Android is asked which app is in front, until the buttons are back.
     */
    fun unfocused(a: LockActivity) {
        val s = session?.takeIf { it.activity === a && !it.over && it.firm } ?: return
        app.main.postDelayed({ if (session === s && !s.over && s.activity === a && a.front && !a.hasWindowFocus() && s.drawn && power.isInteractive) app.worker.execute {
            val o = app.guard.root.openApp(); app.main.post { if (session === s && !s.over && !a.hasWindowFocus()) { if (o != null && o != app.packageName) passed(s); unfocused(a) } } } }, SETTLE_MS * 2)
    }
    private fun passed(s: Session) {
        if (s.waiting) return
        if (s.model.covered()) { opening(s); return }
        if (!s.firm) { app.log.add("Left with Home"); end(s); return }
        s.passed = true; app.log.add("Back to the front"); runCatching { app.startActivity(intent()) }
        app.main.postDelayed({ if (session === s && !s.over && s.activity?.front != true && power.isInteractive) app.worker.execute { if (!s.over) app.guard.root.toFront(app.packageName) } }, 400)
    }

    // ---- from here to the game ----

    /**
     * Something came in front after Hearth was asked: Hearth's small screen, or the game itself. Roost's picture stays until the card has arrived in the middle, and with an app
     * that shows the same card until that one says so, five seconds at most. All that time it is an ordinary lock: the watcher runs and gets its sign of life.
     */
    private fun opening(s: Session) {
        s.waiting = true
        // on trial, or without a watcher, there is no picture over everything that could wait
        if (!s.firm || !curtain.up) { opened(s); return }
        app.log.add(if (s.model.game?.card == true) "Waits for the card of the game’s app" else "The game’s app is in front"); look(s)
    }
    private fun look(s: Session) {
        if (session !== s || s.over || !s.waiting) return
        val t = SystemClock.uptimeMillis() - s.askedAt; val late = t >= FireGameCardSpec.WAIT_MS
        if (late || (s.model.arrived || t >= ARRIVES_MS) && (s.shown || s.model.game?.card != true)) {
            if (late && s.activity?.front == true) { s.waiting = false; s.model.notOpened() } else { if (late) app.log.add("The game’s app didn’t say anything"); opened(s) }
        } else app.main.postDelayed({ look(s) }, LOOK_MS)
    }
    private fun opened(s: Session) { s.waiting = false; s.model.opened(); end(s, stays = true) }
    /** The lockscreen is in front again though a game should be: nothing came after all. It has to stay so for a moment, because one app may go before the next is there. */
    fun returned(a: LockActivity) { val s = session?.takeIf { it.activity === a && it.waiting } ?: return; app.main.postDelayed({ if (session === s && !s.over && s.waiting && a.front && power.isInteractive) { s.waiting = false; app.log.add("The game’s app is gone again"); s.model.notOpened() } }, RETURNS_MS) }

    /** Listened for only while a game starts. Anyone could send it, so all it ever does is let the picture go a little earlier. */
    private var ear: BroadcastReceiver? = null
    private fun listen(s: Session) {
        silent(); val r = object : BroadcastReceiver() { override fun onReceive(c: Context, i: Intent) { if (i.action == FireGameCardSpec.SHOWS && session === s && !s.over) s.shown = true } }
        runCatching { ContextCompat.registerReceiver(app, r, IntentFilter(FireGameCardSpec.SHOWS), ContextCompat.RECEIVER_EXPORTED) }.onSuccess { ear = r }
    }
    private fun silent() { val r = ear ?: return; ear = null; runCatching { app.unregisterReceiver(r) } }

    private fun end(s: Session, stays: Boolean = false) {
        silent(); s.waiting = false; s.over = true; if (session === s) session = null; HomeKeyService.hold(false); if (s.firm) free(); curtain.lower(); uncover()
        val a = s.activity; s.activity = null
        if (stays && a != null && !s.trial) { staying = a; app.main.postDelayed({ if (staying === a) gone() }, STAYS_MS); return }
        a?.leave(); if (!s.trial) { readGame(); buttons(1) }
    }

    private val home: String? by lazy { app.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)?.activityInfo?.packageName }
    private fun front(o: Open?) { val t = o?.task ?: return; if (o.app == home) return; runCatching { app.getSystemService(ActivityManager::class.java).moveTaskToFront(t, ActivityManager.MOVE_TASK_NO_USER_ACTION) }.onFailure { app.log.add("The open app couldn’t be brought back: ${it.javaClass.simpleName}") } }
    /**
     * Back exactly where it was: Android's own gesture area at the bottom can take a finger on the hint for itself and bring the launcher to the front, behind the
     * lockscreen. So a moment after unlocking Roost looks, twice, and if the launcher is there instead of the app that was open, that one comes back.
     */
    private fun backTo(o: Open?, turn: Int = 1) {
        if (o?.task == null || o.app == home || o.app == app.packageName) return
        app.main.postDelayed({ if (session == null && power.isInteractive) app.worker.execute {
            val now = app.guard.root.openTask()
            app.main.post { if (session == null) { if (now != null && now.app == home) { app.log.add("The launcher had come in front: back to the open app"); front(o) } else if (turn < 2) backTo(o, turn + 1) } }
        } }, 250)
    }

    /**
     * A moment after the lockscreen went: do the buttons really go to what is open? If they still go to the lockscreen, or nowhere, it is closed once more. What
     * was found goes into the log, without a name.
     */
    private fun buttons(turn: Int) { app.main.postDelayed({ if (session == null && power.isInteractive) app.worker.execute {
        when (val f = app.guard.root.focus()) {
            null, Root.Focus.APP -> if (turn > 1 && f != null) app.log.add("The buttons are back")
            else -> { app.log.add("After unlocking the buttons go " + (if (f == Root.Focus.LOCK) "still to the lockscreen" else "nowhere") + ". " + controllers())
                app.main.post { if (session == null) { last?.get()?.leave(); if (turn < 4) buttons(turn + 1) } } }
        } } }, 1200) }

    /** The controllers Android knows right now: when buttons do nothing anywhere, this says whether the device still has them. */
    fun controllers(): String { val l = InputDevice.getDeviceIds().toList().mapNotNull { InputDevice.getDevice(it) }.filter { it.sources and InputDevice.SOURCE_GAMEPAD == InputDevice.SOURCE_GAMEPAD || it.sources and InputDevice.SOURCE_JOYSTICK == InputDevice.SOURCE_JOYSTICK }; return if (l.isEmpty()) "Android sees no controller" else "Controllers: " + l.joinToString { it.name } }

    /** After a start Magisk may take a while: root is asked for beforehand, so the first time the screen goes off nothing waits for it. */
    fun warm(turn: Int = 1) { app.worker.execute { if (app.guard.root.check()) { if (turn > 1) app.log.add("Root answered at try $turn"); app.guard.settle(); app.offSound.warm(); app.which.warm() } else if (turn < 30 && app.guard.state.on) app.main.postDelayed({ warm(turn + 1) }, 3000) else app.log.add("Root doesn’t answer") } }


    private fun world(s: Session) = object : LockWorld {
        override fun uptime() = SystemClock.uptimeMillis()
        override fun check(entered: List<Place>, answer: (Boolean) -> Unit) { app.app.work({ app.combination.right(entered) }, answer) }
        override fun unlocked() { if (s.firm) free(); app.log.add("Unlocked"); s.unlocked() }
        override fun leave() { if (s.passed && !s.trial) front(s.from.open); end(s); if (!s.trial) backTo(s.from.open) }
        override fun play(game: Game): Boolean = runCatching {
            val o = ActivityOptions.makeBasic(); if (Build.VERSION.SDK_INT >= 34) o.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
            s.shown = false; s.askedAt = SystemClock.uptimeMillis(); if (game.card) listen(s)
            game.start!!.send(s.activity ?: app, 0, null, null, null, null, o.toBundle()); app.log.add("Asked Hearth to start the game"); true
        }.getOrElse { silent(); app.log.add("Hearth couldn’t be asked: ${it.javaClass.simpleName}"); false }
        override fun notOpened() { silent(); app.log.add("The game didn’t open") }
        override fun removeCombination() { app.log.add("Forgotten: the combination is removed"); app.app.work({ app.combination.remove() }) { app.app.combinationChanged() }; Notes.tell(app, "Your button combination is removed", "Ten minutes went by after five wrong tries. You can set a new one in Roost.") }
        override fun keep(wrong: Int, left: Long) = app.app.change { it.copy(wrong = wrong, forgottenLeft = left) }
        override fun select() = app.app.sounds.select(); override fun launch() = app.app.sounds.launch(); override fun message() = app.app.sounds.message()
    }

    // ---- the last game ----

    fun readGame() { app.app.work({ LastGame.ask(app) }) { g -> game = g }; app.app.artwork.ask() }
    private fun glow(g: Game): Bitmap? { val art = g.art ?: g.cover ?: return null; val d = app.app.pal.isDark; glows?.let { (a, b) -> if (a === art && dark == d) return b }; return runCatching { fireGlow(art, d) }.getOrNull()?.also { glows = art to it; dark = d } }

    // ---- nothing may flash ----

    /** A plain sheet in the lockscreen's own colour, while the screen is off, until the lockscreen is drawn: the game never flashes up before it. */
    private fun cover() {
        if (cover != null) return
        val v = View(app).apply { setBackgroundColor(android.graphics.Color.rgb((app.app.pal.bg.red * 255).toInt(), (app.app.pal.bg.green * 255).toInt(), (app.app.pal.bg.blue * 255).toInt())) }
        if (runCatching { windows.addView(v, Curtain.params()) }.isSuccess) cover = v
    }
    private fun uncover() { val v = cover ?: return; cover = null; runCatching { windows.removeViewImmediate(v) } }

    // ---- for the settings ----

    override val combination get() = app.combination
    override val state get() = app.guard.state
    override var changed: () -> Unit = {}
    fun guardChanged() { changed(); if (!app.guard.state.on) session?.takeIf { !it.trial }?.let { end(it) } }
    override fun on(then: (Refusal?) -> Unit) = app.worker.execute { val no = app.guard.turnOn(); if (no == null) { app.offSound.warm(); app.which.warm() }; app.main.post { then(no) } }
    override fun off(then: () -> Unit) = app.worker.execute { app.guard.turnOff(Off.USER); app.main.post { then() } }
    override fun root(ask: Boolean, then: (Boolean) -> Unit) = app.worker.execute { val r = app.guard.root.check(ask); if (r) app.guard.atStart(); app.main.post { then(r) } }
    override fun tryNow(unlocked: () -> Unit) { app.app.work({ LastGame.ask(app) }) { g -> game = g; session?.let { end(it) }; begin(true, WhichApp.Seen(Open(app.packageName, null)), unlocked); runCatching { (app.device.window ?: app).startActivity(intent()) } } }
    override fun log() = app.log.text() + "\nNow: " + controllers() + (if (state.on) ". Roost is on" else ". Roost is off")
    override fun note(text: String) = app.log.add(text)
    companion object { const val DRAWN_MS = 5000L; const val SETTLE_MS = 250L; const val SHEET_MS = 1500L; const val WAKING_MS = 3000L; const val STAYS_MS = 4000L
        /** Between two looks while a game opens; the longest the card may take to the middle on a busy device; and how long the lockscreen has to be back. */
        const val LOOK_MS = 50L; const val ARRIVES_MS = 1500L; const val RETURNS_MS = 1000L }
}
