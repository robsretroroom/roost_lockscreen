package app.hearth.roost

import android.content.Context
import android.content.Intent
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.hearth.roost.guard.*
import app.hearth.roost.ui.SettingsHome
import app.hearth.roost.ui.SettingsPage
import app.hearth.roost.ui.unit
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.BeforeClass
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters

/**
 * Roost on a real Android 15, with real root: the emulator's own su takes Magisk's place, everything else is as on the handheld. The screen really
 * goes off and on, the buttons are real key events, and Android itself says what is in front and what is blocked.
 */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class DeviceTest {
    companion object {
        private val ins get() = InstrumentationRegistry.getInstrumentation()
        /** Without this flag Android would turn every accessibility service off while the tests run, Roost's own too. */
        private val ui get() = ins.getUiAutomation(android.app.UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)
        /** A command as Android's shell, or as root, with whatever it says. */
        fun sh(script: String, root: Boolean = true): Out {
            val p = ui.executeShellCommandRwe(if (root) "su 0 sh" else "sh")
            ParcelFileDescriptor.AutoCloseOutputStream(p[1]).use { it.write("{\n$script\n} < /dev/null\nr=\$?\necho\necho roost-end \$r\n".toByteArray()) }
            ParcelFileDescriptor.AutoCloseInputStream(p[2]).use { e -> val t = ParcelFileDescriptor.AutoCloseInputStream(p[0]).use { it.readBytes().decodeToString() }; val err = e.readBytes().decodeToString(); val i = t.lastIndexOf("roost-end "); if (i < 0) return Out(-1, "$t$err"); return Out(t.substring(i + 10).trim().toInt(), t.substring(0, i).trimEnd()) }
        }
        @BeforeClass @JvmStatic fun before() { RoostApp.given = shell; sh("appops set ${ins.targetContext.packageName} SYSTEM_ALERT_WINDOW allow; pm grant ${ins.targetContext.packageName} android.permission.POST_NOTIFICATIONS; settings put system screen_off_timeout 600000; settings put global hide_error_dialogs 1; locksettings set-disabled false\n# Android's one-time hint about full screen, long seen on a device that is in use\nsettings put secure immersive_mode_confirmations confirmed") }
        /** While false there is no root, as after it was taken away in Magisk. */
        @Volatile var root = true
        /** Android's sign for "Home is blocked", StatusBarManager.DISABLE_HOME. */
        const val HOME = 0x00200000L
        /** The next question which app is open gets no answer: the first one, asked while it locks, and the second one, beside it. [hangs]: and the second one takes its time. */
        @Volatile var missFirst = false; @Volatile var missSecond = false; @Volatile var hangs = 0L
        private fun missed(cmd: String): Boolean { if (cmd != Root.OPEN_APP) return false; if (Thread.currentThread().name == "RoostFinds") { if (hangs > 0) Thread.sleep(hangs); return missSecond }; if (missFirst) { missFirst = false; return true }; return false }
        val shell = Shell { cmd, _ -> if (!root) null else if (missed(cmd)) Out(0, "  mCurrentFocus=null\n  mFocusedApp=null") else sh(cmd) }
    }
    private val ctx: Context get() = ins.targetContext; private val app get() = ctx.applicationContext as RoostApp
    private fun until(what: String, ms: Long = 10_000, f: () -> Boolean) { val end = SystemClock.uptimeMillis() + ms; while (SystemClock.uptimeMillis() < end) { if (f()) return; Thread.sleep(100) }; throw AssertionError("still waiting: $what\nfront: ${front()}\n${sh("dumpsys window displays | grep -E 'mCurrentFocus|mFocusedApp=|mFocusedWindow'").text}\nsession: ${app.locker.session?.let { "drawn ${it.drawn}, front ${it.activity?.front}, focus ${it.activity?.hasWindowFocus()}, ${it.model.phase} ${it.model.share}, ${it.model.trace}" }}\nlog:\n${app.log.text().lines().takeLast(12).joinToString("\n")}\nAndroid:\n${sh("logcat -b events -d | grep -E 'wm_(create|resume|pause|stop|finish|set_resumed|task)|am_anr|input_focus|am_crash' | tail -26 | cut -c1-170; logcat -d -s ActivityTaskManager:I WindowManager:I | tail -16 | cut -c1-260").text}") }
    private fun front(): String? = Root(shell2).openApp()
    private val shell2 = Shell { cmd, _ -> sh(cmd) }
    private fun lockFront() = sh("dumpsys window displays | grep mFocusedApp=").text.contains("LockActivity")
    private fun flags() = sh("dumpsys statusbar | grep -iE 'mDisabled|what1|pkg='").text
    private fun blocked() = Regex("mDisabled1=0x([0-9a-fA-F]+)").findAll(sh("dumpsys statusbar").text).any { it.groupValues[1].toLong(16) and HOME != 0L }
    private fun power(on: Boolean) { sh("input keyevent ${if (on) "KEYCODE_WAKEUP" else "KEYCODE_SLEEP"}") }
    private fun key(code: Int, ms: Long) { val t = SystemClock.uptimeMillis(); fun e(a: Int, r: Int = 0) = ui.injectInputEvent(KeyEvent(t, SystemClock.uptimeMillis(), a, code, r, 0, 0, 0, KeyEvent.FLAG_FROM_SYSTEM, InputDevice.SOURCE_GAMEPAD), true)
        e(0); Thread.sleep(ms); e(1) }
    /** The lockscreen is drawn, in front, and gets the buttons. */
    private fun awake() { until("awake and drawn") { app.locker.session?.let { it.drawn && it.activity?.front == true && it.activity?.hasWindowFocus() == true } == true }; Thread.sleep(300) }
    private fun hold(code: Int = KeyEvent.KEYCODE_BUTTON_A) = key(code, 1400)
    /** The recent apps, past the service that swallows their button. A slow emulator brings them seconds later: only when they have come and gone does the next press count. */
    private fun recents() { fun times() = app.log.text().lines().count { "Back to the front" in it }
        val n = times(); sh("input keyevent KEYCODE_APP_SWITCH"); val end = SystemClock.uptimeMillis() + 8000; while (times() == n && SystemClock.uptimeMillis() < end) Thread.sleep(100); Thread.sleep(800); until("nor do the recent apps") { lockFront() }; awake() }
    /** Another app stands for the game. */
    private fun openOther() { sh("am start -W -a android.settings.SETTINGS"); until("the other app is open") { front() == "com.android.settings" } }
    private fun turn(on: Boolean): Any? { var r: Any? = "none"; val l = java.util.concurrent.CountDownLatch(1); if (on) app.locker.on { r = it; l.countDown() } else app.locker.off { l.countDown() }; assertTrue(l.await(30, java.util.concurrent.TimeUnit.SECONDS)); return r }
    /** Roost's picture over everything, as Android lists it. */
    private fun curtain() = sh("dumpsys window windows | grep -c 'Window{.*RoostCurtain'").text.trim().toIntOrNull().let { it != null && it > 0 }
    private fun service() = sh("dumpsys activity services ${ctx.packageName}").text.contains("LockService")

    @Before fun ready() { root = true; power(true); val k = ctx.getSystemService(android.app.KeyguardManager::class.java); until("Android's own lockscreen is away, as it is for somebody who opens Roost") { if (k.isKeyguardLocked) { sh("wm dismiss-keyguard"); Thread.sleep(400) }; !k.isKeyguardLocked && app.locker.session == null }; app.combination.remove(); sh("cmd statusbar send-disable-flag none"); app.app.change { it.copy(setupDone = true, tourDone = true, wrong = 0) } }
    @After fun after() { root = true; missFirst = false; missSecond = false; hangs = 0; sh("dumpsys battery reset"); RoostApp.asked = null; RoostApp.heard = null; app.app.change { it.copy(sounds = true) }; sh("settings put system screen_off_timeout 600000"); app.combination.remove(); turn(false); power(true); sh("cmd statusbar send-disable-flag none") }

    @Test fun a_theCommandsAreThere() { assertEquals(Out(0, "").code, sh(Root.CHECK).code); val r = app.guard.root; assertTrue(r.check()); assertEquals(false, r.lockDisabled()); assertTrue(r.setLockDisabled(true)); assertEquals(true, r.lockDisabled()); assertTrue(r.setLockDisabled(false)); openOther(); assertEquals("com.android.settings", r.openApp())
        assertFalse("nothing is blocked yet: ${flags()}", blocked()); assertEquals(0, sh(Watcher.BLOCK).code); assertTrue("Android blocks: ${flags()}", blocked()); assertEquals(0, sh(Watcher.FREE).code); assertFalse("and frees: ${flags()}", blocked()) }

    @Test fun b_offAndOnAndBackWhereItWas() { openOther(); assertNull(turn(true)); assertEquals(true, app.guard.root.lockDisabled()); until("it listens") { service() }
        repeat(3) { power(false); until("the lockscreen is up") { lockFront() }; power(true); awake(); assertEquals("com.android.settings", app.locker.session!!.open); assertTrue("Home does nothing, also without a combination", blocked()); hold(); until("back exactly where it was") { front() == "com.android.settings" }; assertNull(app.locker.session); until("free", 4000) { !blocked() }; assertFalse("the sheet is away", curtain()) }
        Thread.sleep(6000); assertTrue("five seconds later it is still on", app.guard.state.on); turn(false); assertEquals(false, app.guard.root.lockDisabled()); power(false); Thread.sleep(1500); power(true); Thread.sleep(1500); assertFalse("off is off", lockFront()) }

    /** What the screen shows, in rough. */
    private fun picture(): IntArray { val b = ui.takeScreenshot()!!.copy(android.graphics.Bitmap.Config.ARGB_8888, false); return IntArray(40 * 24) { b.getPixel((it % 40) * b.width / 40 + 3, (it / 40) * b.height / 24 + 3) } }
    private fun far(a: IntArray, b: IntArray) = a.indices.count { i -> (0..16 step 8).any { kotlin.math.abs((a[i] shr it and 255) - (b[i] shr it and 255)) > 7 } }
    /** Home gets through, as if the service that swallows it weren't there: with real screenshots, nothing of the app behind can be seen. */
    private fun nothingShinesThrough() { until("the picture is over everything") { curtain() }; Thread.sleep(500); val before = picture(); assertTrue("the screenshot shows something", before.toSet().size > 3); var most = 0; var worst = before
        repeat(3) { sh("input keyevent KEYCODE_HOME"); repeat(8) { val p = picture(); if (far(before, p) > most) { most = far(before, p); worst = p } }; until("Home brings nobody past it") { lockFront() && app.locker.session?.activity?.front == true } }
        // the last row is where Android draws its own bar over everything; the minute may change meanwhile. The picture itself must not move
        assertTrue("another app shines through, or the picture jumps: $most of ${before.size}\n${(0 until 24).joinToString("\n") { y -> (0 until 40).joinToString("") { x -> val i = y * 40 + x; if ((0..16 step 8).any { k -> kotlin.math.abs((before[i] shr k and 255) - (worst[i] shr k and 255)) > 7 }) "#" else "." } }}\nbefore ${before.slice(listOf(100, 420, 500, 780, 900)).joinToString { "%06x".format(it and 0xffffff) }} then ${worst.slice(listOf(100, 420, 500, 780, 900)).joinToString { "%06x".format(it and 0xffffff) }}", most < before.size / 8) }

    @Test fun c_homeDoesNothingWithoutACombination() { openOther(); assertNull(turn(true)); power(false); until("up") { lockFront() }; power(true); awake(); nothingShinesThrough(); recents(); hold(); until("unlocked") { app.locker.session == null && !lockFront() }; until("free", 4000) { !blocked() }; assertFalse(curtain()) }

    /** The sheet takes the touches: a finger on the hint unlocks, also when no button works. */
    @Test fun j_aFingerUnlocks() { app.app.change { it.copy(lastGame = false) }; openOther(); assertNull(turn(true)); repeat(3) { round -> if (round > 0) until("free again") { !blocked() }; power(false); until("up") { lockFront() }; until("blocked") { blocked() }; /* off for a moment, as a device is: Android's own gesture area hears a little later that Home is blocked */ Thread.sleep(1500); power(true); awake(); until("the sheet is there") { curtain() }
        val m = android.util.DisplayMetrics().also { @Suppress("DEPRECATION") ctx.getSystemService(android.hardware.display.DisplayManager::class.java).getDisplay(0).getRealMetrics(it) }; val u = unit(m.widthPixels.toFloat(), m.heightPixels.toFloat(), m.density)
        // the hint stands at the right end of the bar; its key is somewhere there, whatever the word's width
        val y = (m.heightPixels - 28 * u).toInt(); var x = (m.widthPixels - 40 * u).toInt(); sh("input swipe $x $y $x $y 1500"); until("a finger unlocked it, round $round") { app.locker.session == null && front() == "com.android.settings" } } }

    /** Back, once, when the power button turns the screen off; silent when it goes off by itself, when nobody says why, with the sounds off and with Roost off. Locking never waits. */
    @Test fun m_theSoundOfThePowerButton() { val heard = java.util.concurrent.atomic.AtomicInteger(); RoostApp.heard = { heard.incrementAndGet() }; val screen = ctx.getSystemService(android.os.PowerManager::class.java); fun said(t: String) = app.log.text().lines().count { t in it }
        fun off(what: String, ms: Long = 10_000, press: Boolean = true) { until("$what: the screen is on") { screen.isInteractive }; if (press) sh("input keyevent KEYCODE_POWER"); until("$what: the screen goes off", ms) { !screen.isInteractive } }
        fun locks(what: String, n: Int) { until("$what: locked") { lockFront() && blocked() }; Thread.sleep(2500); assertEquals("$what\n${sh("dumpsys power | grep -i reason").text}\n${app.log.text().lines().takeLast(8).joinToString("\n")}", n, heard.get()); power(true); awake() }
        fun unlock() { hold(); until("unlocked") { app.locker.session == null && !lockFront() }; until("free", 4000) { !blocked() } }
        openOther(); assertNull(turn(true)); println("SLEEP ${sh(Root.SLEEP_REASON).text}"); off("the power button"); locks("the power button", 1); off("the lockscreen is there already"); locks("the lockscreen is there already", 2); unlock(); assertEquals("unlocking is no press of the power button", 2, heard.get())
        val self = said("by itself (timeout)"); /* the emulator stays awake while it is plugged in */ val stay = sh("settings get global stay_on_while_plugged_in").text.trim(); sh("settings put global stay_on_while_plugged_in 0; dumpsys battery unplug; settings put system screen_off_timeout 1000"); off("by itself", 60_000, press = false); sh("settings put system screen_off_timeout 600000; dumpsys battery reset; settings put global stay_on_while_plugged_in ${stay.toIntOrNull() ?: 0}"); locks("by itself", 2); assertEquals("Android says why", self + 1, said("by itself (timeout)")); unlock()
        val asks = java.util.concurrent.atomic.AtomicInteger(); RoostApp.asked = Shell { _, _ -> asks.incrementAndGet(); Out(0, "") }; off("the reason not known"); locks("the reason not known", 2); assertEquals(1, asks.get()); unlock()
        RoostApp.asked = Shell { _, _ -> throw IllegalStateException() }; off("the question fails"); locks("the question fails", 2); unlock()
        RoostApp.asked = Shell { _, _ -> Thread.sleep(9000); Out(0, "mLastGlobalSleepReason=power_button") }; off("the question hangs"); val t = SystemClock.uptimeMillis(); until("locked all the same", 5000) { lockFront() && blocked() }; println("LOCKED ${SystemClock.uptimeMillis() - t} ms while the question hangs"); locks("the question hangs", 2); unlock(); Thread.sleep(7000); assertEquals("nor later", 2, heard.get())
        RoostApp.asked = Shell { c, _ -> asks.incrementAndGet(); sh(c) }; asks.set(0); app.app.change { it.copy(sounds = false) }; off("Interface sounds off"); locks("Interface sounds off", 2); unlock(); app.app.change { it.copy(sounds = true) }
        turn(false); asks.set(0); off("Roost is off"); Thread.sleep(2500); assertEquals("Roost is off", 2, heard.get()); assertEquals("nobody asks", 0, asks.get()); power(true) }

    /** Roost's own service goes on and off, and somebody else's stays. */
    @Test fun k_otherServicesStay() { val r = ctx.contentResolver; val key = android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES; fun now() = android.provider.Settings.Secure.getString(r, key).orEmpty()
        val other = "${ins.context.packageName}/app.hearth.roost.other.OtherService"; sh("settings put secure $key $other"); try { assertNull(turn(true)); until("both are on: ${now()}") { now().split(':').let { l -> l.size == 2 && other in l } }; until("Android has connected it") { HomeKeyService.there }; assertFalse("it asks for no button while Roost isn't locked", HomeKeyService.holds)
            power(false); until("up") { lockFront() }; power(true); awake(); until("now it does") { HomeKeyService.holds }; hold(); until("and no longer") { app.locker.session == null && !HomeKeyService.holds }; turn(false); assertEquals("the other one stays", other, now()) } finally { sh("settings put secure $key ''") } }

    /** Root goes away while Roost is locked: within five seconds nothing of it is left. */
    @Test fun l_rootGoesWhileLocked() { val mine = List(4) { Place.L1 }; app.combination.save(mine); openOther(); assertNull(turn(true)); power(false); until("up") { lockFront() }; power(true); awake(); Thread.sleep(3500); val t = SystemClock.uptimeMillis(); root = false; while (app.locker.session != null || curtain()) { assertTrue("still locked", SystemClock.uptimeMillis() - t < 5000); Thread.sleep(100) }; until("the watcher frees", 6000) { !blocked() }; assertFalse(app.guard.state.on); root = true }

    @Test fun d_withACombination() { val mine = listOf(Place.UP, Place.EAST, Place.L1, Place.SOUTH); app.combination.save(mine); openOther(); assertNull(turn(true)); power(false); until("up") { lockFront() }; until("blocked") { blocked() }; power(true); awake()
        nothingShinesThrough(); recents()
        hold(); Thread.sleep(200); assertEquals(LockModel.Phase.COMBINATION, app.locker.session!!.model.phase); fun tap(vararg c: Int) = c.forEach { key(it, 60); Thread.sleep(60) }
        tap(KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_UP); until("a wrong one clears itself") { app.locker.session!!.model.wrong == 1 && app.locker.session!!.model.entered == 0 }; assertTrue(blocked())
        tap(KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_BUTTON_A); until("open") { app.locker.session == null && !lockFront() }; until("free", 3000) { !blocked() }; assertFalse("and the picture is away", curtain())
        // and once more, straight after
        power(false); until("up again") { lockFront() }; until("blocked again") { blocked() }; turn(false); until("turning off frees") { !blocked() }; assertEquals(false, app.guard.root.lockDisabled()) }

    /** The watcher runs on its own and looks after a process that isn't Roost's: when that one is gone, or falls silent, Android is free again. */
    @Test fun e_theWatcherOnAndroid() { val d = "/data/local/tmp/roost-test"; sh("rm -rf $d; mkdir -p $d; sleep 600 > /dev/null 2>&1 & echo \$! > $d.pid"); val pid = sh("cat $d.pid").text.trim().toInt(); sh("echo '7 1' > $d/beat; : > $d/pulse; : > $d/freed"); assertTrue(app.guard.root.watch(d, pid, 7)); until("blocked") { blocked() }; sh("kill -9 $pid"); until("free when it is gone", 5000) { !blocked() }; assertEquals("7 gone", sh("cat $d/freed").text.trim())
        sh("sleep 600 > /dev/null 2>&1 & echo \$! > $d.pid"); sh("echo '8 1' > $d/beat; : > $d/freed"); assertTrue(app.guard.root.watch(d, sh("cat $d.pid").text.trim().toInt(), 8)); until("blocked") { blocked() }; until("free when it hangs", 12_000) { !blocked() }; assertEquals("8 hanging", sh("cat $d/freed").text.trim()); sh("kill \$(cat $d.pid); rm -rf $d $d.pid") }

    @Test fun f_rootIsGone() { RoostApp.running = 3_600_000L; openOther(); assertNull(turn(true)); root = false; power(false); until("it turns itself off", 15_000) { !app.guard.state.on }; power(true); Thread.sleep(1500); assertFalse(lockFront()); assertTrue("Android's lockscreen is still owed", app.guard.state.owed); root = true; val l = java.util.concurrent.CountDownLatch(1); app.locker.root(false) { l.countDown() }; l.await(20, java.util.concurrent.TimeUnit.SECONDS); assertFalse(app.guard.state.owed); assertEquals(false, app.guard.root.lockDisabled()) }

    @Test fun g_aPinIsLeftAlone() { sh("locksettings set-pin 1234", root = true); try { until("the PIN is set") { app.device.hasPin() }; assertEquals(Refusal.PIN, turn(true)); assertFalse(app.guard.state.on) } finally { sh("locksettings clear --old 1234") }; until("the PIN is gone") { !app.device.hasPin() } }

    @Test fun i_aWallpaper() { val b = android.graphics.Bitmap.createBitmap(2600, 1300, android.graphics.Bitmap.Config.ARGB_8888).apply { eraseColor(0xFF336699.toInt()) }; val o = java.io.ByteArrayOutputStream(); b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o); val w = Wallpaper(java.io.File(ctx.cacheDir, "wall")); val n = w.take(o.toByteArray().inputStream(), 5)!!; val p = w.picture(n, 12)!!; assertEquals(1920, p.width); assertEquals(960, p.height); assertEquals(0x99.toDouble(), (p.getPixel(0, 0) and 255).toDouble(), 4.0); assertNull(w.take("nothing".byteInputStream(), 6)); w.keepOnly("") }

    /** The card and X, by what was in front when the screen went off: another app, a game's app, and what Android doesn't say the first time, or not at all. Holding A always goes back to it. */
    @Test fun n_theLastGame() { app.app.change { it.copy(lastGame = true, sounds = true) }; assertNotNull("Hearth's stand-in answers", LastGame.ask(ctx)); app.main.post { app.locker.readGame() }; assertNull(turn(true)); val game = ins.context.packageName
        fun said(t: String): Int { return app.log.text().lines().count { it.endsWith(t) } }; fun m(): LockModel { return app.locker.session!!.model }; fun card(): String = m().let { if (it.card == null) "no card" else if (it.stillRunning) "still running" else "last played" }
        fun off() { /* what Roost asks after unlocking is over by then */ Thread.sleep(3500); power(false) }; fun locked() { until("up") { lockFront() && blocked() } }
        fun back(to: String) { power(true); awake(); hold(); until("back where it was: $to") { app.locker.session == null && front() == to }; until("free") { !blocked() } }
        fun openGame() { sh("am start -W -n $game/app.hearth.roost.other.FakeGame --es how silent"); until("the game is open") { front() == game } }
        openOther(); off(); locked(); assertEquals("last played", card()); assertTrue(m().canPlay); back("com.android.settings")
        val running = said("X is hidden: a game’s app is open"); openGame(); off(); locked(); assertEquals("still running", card()); assertFalse(m().canPlay); assertEquals(running + 1, said("X is hidden: a game’s app is open"))
        power(true); awake(); hold(KeyEvent.KEYCODE_BUTTON_X); Thread.sleep(500); assertEquals("X does nothing", LockModel.Phase.REST, m().phase); power(false); Thread.sleep(1500); locked(); assertEquals("locked twice, it is still known", "still running", card()); back(game)
        // a miss that is answered the second time
        val again = said("asks again"); openOther(); Thread.sleep(3500); missFirst = true; power(false); locked(); until("the card follows") { card() == "last played" && m().canPlay }; assertEquals("com.android.settings", app.locker.session!!.open); assertEquals(again + 1, said("asks again")); back("com.android.settings")
        // a miss that stays: no card and no X, locked twice, and Roost's own name never counts
        val none = said("X is hidden: can’t tell which app is open"); Thread.sleep(3500); missFirst = true; missSecond = true; power(false); locked(); until("it says why") { said("X is hidden: can’t tell which app is open") > none }; assertEquals("no card", card()); assertFalse(m().canPlay); missSecond = false
        power(true); awake(); power(false); Thread.sleep(1500); locked(); assertEquals("no card", card()); assertNull(app.locker.session!!.open); back("com.android.settings"); off(); locked(); assertEquals("asked anew", "last played", card()); assertTrue(m().canPlay); back("com.android.settings")
        // the second question hangs: locking doesn't wait, and by then Android names Roost, which is no answer
        Thread.sleep(3500); missFirst = true; hangs = 6000; val t = SystemClock.uptimeMillis(); power(false); until("locked all the same", 5000) { lockFront() && blocked() }; println("LOCKED ${SystemClock.uptimeMillis() - t} ms while the second question hangs"); Thread.sleep(7500); assertEquals("no card", card()); assertNull("never Roost's own name", app.locker.session!!.open); back("com.android.settings")
        for (l in app.log.text().lines()) for (n in listOf("Lantern", game, "com.android.settings", "FakeGame")) assertFalse("a name in the log: $l", n in l) }

    /** The settings close at once, with B and with Android's back: press and release, from a page over the cards. */
    @Test fun o_theSettingsClose() { fun back(code: Int, source: Int) { val t = SystemClock.uptimeMillis(); for (a in 0..1) ui.injectInputEvent(KeyEvent(t, SystemClock.uptimeMillis(), a, code, 0, 0, 0, 0, KeyEvent.FLAG_FROM_SYSTEM, source), true); Thread.sleep(700) }
        for ((code, source) in listOf(KeyEvent.KEYCODE_BUTTON_B to InputDevice.SOURCE_GAMEPAD, KeyEvent.KEYCODE_BACK to InputDevice.SOURCE_KEYBOARD)) { openOther(); app.main.post { app.app.goHome() }; ctx.startActivity(Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); until("Roost's own page") { sh("dumpsys window displays | grep mCurrentFocus=").text.contains("MainActivity") }; Thread.sleep(1500); ins.runOnMainSync { app.app.open(SettingsPage(app.app, 4)) }; Thread.sleep(700)
            back(code, source); assertTrue("$code: back on the cards", app.app.top is SettingsHome); assertEquals("card:4", app.app.top!!.focus.at); assertEquals(ctx.packageName, front()); back(code, source); until("$code: closed at once") { front() != ctx.packageName }; assertTrue("without a question", app.app.overlays.isEmpty()) } }

    /** The first page closes when B is let go, and only for a press that began there: the app behind it never gets half of one. */
    @Test fun q_bLeavesWhenItIsLetGo() { var t = 0L
        fun event(a: Int, code: Int, flags: Int = 0) = KeyEvent(t, SystemClock.uptimeMillis(), a, code, 0, 0, 0, 0, KeyEvent.FLAG_FROM_SYSTEM or flags, InputDevice.SOURCE_GAMEPAD)
        fun real(a: Int, code: Int) { if (a == KeyEvent.ACTION_DOWN) t = SystemClock.uptimeMillis(); ui.injectInputEvent(event(a, code), true); Thread.sleep(700) }
        // straight to the window: Android itself never sends half a press on demand
        fun direct(a: Int, code: Int, flags: Int = 0) { ins.runOnMainSync { app.device.window!!.dispatchKeyEvent(event(a, code, flags)) }; Thread.sleep(700) }
        fun here(what: String) { Thread.sleep(700); assertEquals(what, ctx.packageName, front()) }
        fun show() { openOther(); ins.runOnMainSync { app.app.goHome() }; ctx.startActivity(Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); until("Roost's own page") { sh("dumpsys window displays | grep mCurrentFocus=").text.contains("MainActivity") }; Thread.sleep(1500) }
        val b = KeyEvent.KEYCODE_BUTTON_B; val before = app.app.s
        try { for (code in listOf(b, KeyEvent.KEYCODE_BUTTON_A)) { ins.runOnMainSync { app.app.change { it.copy(confirmIsB = code != b) } }; show(); real(KeyEvent.ACTION_DOWN, code); here("$code is still down"); real(KeyEvent.ACTION_UP, code); until("$code was let go") { front() != ctx.packageName } }
            ins.runOnMainSync { app.app.change { it.copy(confirmIsB = false) } }; show(); direct(KeyEvent.ACTION_UP, b); here("it went down somewhere else"); direct(KeyEvent.ACTION_DOWN, b); direct(KeyEvent.ACTION_UP, b, KeyEvent.FLAG_CANCELED); here("Android cancelled it")
            direct(KeyEvent.ACTION_DOWN, b); openOther(); ctx.startActivity(Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); until("back in Roost") { front() == ctx.packageName }; Thread.sleep(1500); direct(KeyEvent.ACTION_UP, b); here("another app came in between") } finally { ins.runOnMainSync { app.app.change { before } } } }

    @Test fun h_theSettingsOpen() { ctx.startActivity(Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); until("Roost's own page") { front() == ctx.packageName }; Thread.sleep(1500); assertEquals(ctx.packageName, front()) }

    /** Every way to unlock, and that none of them leaves anything stuck: a finger and a combination, back with Select and with a finger, wrong, right, and held A without one. */
    @Test fun p_everyWayToUnlock() { val mine = listOf(Place.UP, Place.EAST, Place.L1, Place.SOUTH); app.app.change { it.copy(lastGame = false) }; app.combination.save(mine); openOther(); assertNull(turn(true)); fun m() = app.locker.session!!.model
        val d = android.util.DisplayMetrics().also { @Suppress("DEPRECATION") ctx.getSystemService(android.hardware.display.DisplayManager::class.java).getDisplay(0).getRealMetrics(it) }; val u = unit(d.widthPixels.toFloat(), d.heightPixels.toFloat(), d.density); val x = (d.widthPixels - 40 * u).toInt(); /* near the bar's upper edge: a finger counts in its whole height since rc10, and there Android's gesture area, which takes a finger at the very bottom for itself, doesn't reach. On the hint itself: j_aFingerUnlocks */ val y = (d.heightPixels - 52 * u).toInt()
        fun finger() { sh("input swipe $x $y $x $y 1500"); Thread.sleep(300) }; fun tap(vararg c: Int) { c.forEach { key(it, 60); Thread.sleep(60) } }; fun phase(what: String, p: LockModel.Phase) { until(what) { m().phase == p }; assertTrue("$what: still locked", lockFront() && blocked()) }
        fun lock() { /* Android's own gesture area hears a little later that Home is blocked */ until("free before") { !blocked() }; power(false); until("up") { lockFront() && blocked() }; Thread.sleep(1500); power(true); awake() }; fun unlocked(what: String) { until("$what unlocks") { app.locker.session == null && front() == "com.android.settings" }; until("$what frees", 4000) { !blocked() }; assertFalse(curtain()) }
        lock(); finger(); phase("a finger leads to the combination", LockModel.Phase.COMBINATION); finger(); phase("a finger on B, nothing entered: back", LockModel.Phase.REST); finger(); phase("a finger again", LockModel.Phase.COMBINATION); tap(KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_UP); assertEquals(2, m().entered); tap(KeyEvent.KEYCODE_BUTTON_SELECT); phase("Select goes back", LockModel.Phase.REST); tap(KeyEvent.KEYCODE_BUTTON_SELECT); phase("and does nothing there", LockModel.Phase.REST)
        hold(); phase("held A", LockModel.Phase.COMBINATION); tap(*IntArray(4) { KeyEvent.KEYCODE_DPAD_UP }); until("a wrong one clears itself") { m().wrong == 1 && m().entered == 0 }; phase("wrong", LockModel.Phase.COMBINATION); val right = intArrayOf(KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_BUTTON_A); tap(*right); unlocked("the right one")
        lock(); finger(); phase("by finger", LockModel.Phase.COMBINATION); tap(*right); unlocked("a finger and the right one"); app.combination.remove(); lock(); finger(); unlocked("a finger"); lock(); hold(); unlocked("held A") }
}
