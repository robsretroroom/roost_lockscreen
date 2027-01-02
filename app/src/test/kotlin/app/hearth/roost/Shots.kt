package app.hearth.roost

import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import app.hearth.roost.firelight.FireSound
import app.hearth.roost.guard.*
import app.hearth.roost.ui.*
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.nio.file.Files
import java.time.Duration

const val WIDE = "w1280dp-h720dp-land-mdpi"      // a handheld, 16:9
const val SQUARE = "w960dp-h720dp-land-mdpi"     // a handheld, 4:3
const val PHONE = "w412dp-h916dp-port-hdpi"      // a phone, held upright
const val SMALL = "w640dp-h360dp-land-hdpi"      // the smallest screen that shows the panel in the settings
const val PHONE_SIDE = "w916dp-h412dp-land-hdpi" // the same phone, held sideways
const val EVEN = "w720dp-h720dp-mdpi"           // a square screen
const val SMALL_PHONE = "w360dp-h640dp-port-xhdpi"

/** Tuesday, 29 December 2026, 21:47: the time of every picture. */
val NOW: Long = java.util.Calendar.getInstance().apply { set(2026, 11, 29, 21, 47, 0); set(java.util.Calendar.MILLISECOND, 0) }.timeInMillis

/** A device that isn't there. */
class PlayDevice : Device {
    var pin = false; var over = true; var notes = true; var inst = true; var hearth = false; var left = false; var copied = ""; var security = 0; var asked = ArrayList<String>()
    override fun now() = NOW
    override fun battery() = 82
    override fun hasPin() = pin
    override fun openSecurity() { security++ }
    override fun hasOverlay() = over
    override fun askOverlay() { asked += "over" }
    override fun hasNotifications() = notes
    override fun askNotifications() { asked += "notes" }
    override fun hasInstall() = inst
    override fun askInstall() { asked += "install" }
    override fun install(f: File): Boolean { installs++; return true }
    override fun installed(apk: File): Boolean? = null
    override fun copyText(label: String, text: String) { copied = text }
    override fun leave() { left = true }
    var image: ByteArray? = null
    override fun pickImage(then: (java.io.InputStream?) -> Unit) = then(image?.inputStream())
    override fun hearthInstalled() = hearth
    /** The background Hearth names, its bytes by their address, and how often Hearth was asked and a picture was read. */
    var art: Art = Art.None; val arts = HashMap<String, () -> ByteArray>(); var artAsked = 0; var artRead = 0
    override fun lastArt(): Art { artAsked++; return art }
    override fun openArt(address: String): java.io.InputStream? { artRead++; return arts[address]?.invoke()?.inputStream() }
    /** A controller was noticed, though the setting "Controller" says how it looks. */
    var pad = true; override fun pad() = pad
    var clock24 = true; override fun h24() = clock24; var installs = 0
    val pages = ArrayList<String>()
    override fun openPage(url: String) { pages += url }
    override fun asset(name: String): String? = (if (name == "licences/CHANGELOG.md" || name == "licences/NOTICE.md" || name == "licences/LICENSE") File("../" + name.substringAfter('/')) else File("../$name")).takeIf { it.isFile }?.readText()
}
/** Turns the lockscreen on and off without one. */
class PlayKeeper(dir: File, private val device: PlayDevice) : Keeper {
    override val combination = Combination(File(dir, "combination.json")); override var state = GuardState(); override var changed: () -> Unit = {}
    var root = true; var tried = 0; var opens = true
    override fun on(then: (Refusal?) -> Unit) { val no = if (device.pin) Refusal.PIN else if (!device.over) Refusal.OVERLAY else if (!root) Refusal.ROOT else null; if (no == null) state = GuardState(on = true, before = "on"); then(no) }
    override fun off(then: () -> Unit) { state = GuardState(); then() }
    override fun root(ask: Boolean, then: (Boolean) -> Unit) = then(root)
    override fun tryNow(unlocked: () -> Unit) { tried++; if (opens) unlocked() }
    val notes = ArrayList<String>(); override fun note(text: String) { notes += text }
    override fun log() = "2026-12-29 21:47:00  Turned on"
}
/** One short press while a combination is entered. */
fun App.tap(p: Place) { entering?.invoke(p); letGo?.invoke(p) }
/** The sounds, written down instead of played. */
class PlaySounds : Sounds() { val heard = ArrayList<FireSound>(); var splashed = 0; override fun out(x: FireSound) { heard += x }; override fun splash() { splashed++ }; override fun stopSplash() {} }

/** A drawn picture that stands for a game's artwork. */
fun scene(w: Int, h: Int): Bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { b -> val c = Canvas(b); val p = Paint(Paint.ANTI_ALIAS_FLAG); fun col(x: Long) { p.color = x.toInt() }
    col(0xFF2B4A5C); c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p); col(0xFFC98A5A); c.drawRect(0f, h * .35f, w.toFloat(), h * .72f, p); col(0xFFFFE0A8); c.drawCircle(w * .66f, h * .39f, h * .13f, p); col(0xFF5B4A5E); c.drawPath(android.graphics.Path().apply { moveTo(0f, h * .6f); lineTo(w * .2f, h * .32f); lineTo(w * .4f, h * .55f); lineTo(w * .6f, h * .36f); lineTo(w.toFloat(), h * .6f); lineTo(w.toFloat(), h.toFloat()); lineTo(0f, h.toFloat()); close() }, p); col(0xFF1B2D28); c.drawRect(0f, h * .84f, w.toFloat(), h.toFloat(), p) }

/** What the lockscreen asks for, answered by the test. */
class PlayLock(val combination: Combination? = null) : LockWorld {
    var time = 100_000L; var free = 0; var left = 0; var played = 0; var removed = 0; var canAsk = true; var later: (() -> Unit)? = null; var wait = false; val heard = ArrayList<String>(); var kept = 0 to 0L
    override fun uptime() = time
    override fun check(entered: List<Place>, answer: (Boolean) -> Unit) { val f = { answer(combination!!.right(entered)) }; if (wait) later = f else f() }
    override fun unlocked() { free++ }
    override fun leave() { left++ }
    override fun play(game: Game): Boolean { played++; return canAsk }
    var notOpened = 0; override fun notOpened() { notOpened++ }
    override fun removeCombination() { removed++; combination?.remove() }
    override fun keep(wrong: Int, left: Long) { kept = wrong to left }
    override fun select() { heard += "select" }; override fun launch() { heard += "launch" }; override fun message() { heard += "notify" }
}

/** The real app on that device. What it shows is drawn as a picture into build/screens. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = WIDE, application = android.app.Application::class)
abstract class Shots {
    @get:Rule(order = -1) val quick = QuickClock()
    @get:Rule(order = -1) val fresh = FreshFrames()
    @get:Rule(order = 0) val register = object : TestWatcher() { override fun starting(d: Description) { val a = RuntimeEnvironment.getApplication(); shadowOf(a.packageManager).addActivityIfNotPresent(ComponentName(a, ComponentActivity::class.java)) } }
    @get:Rule(order = 1) val rule = createComposeRule()
    val dir: File = Files.createTempDirectory("roost").toFile(); val device = PlayDevice(); val keeper by lazy { PlayKeeper(dir, device) }; val sounds = PlaySounds(); lateinit var app: App
    /** Where the app does what takes a moment. Here that is at once, unless a test wants to wait. */
    var io: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.Unconfined
    @Before fun english() { java.util.Locale.setDefault(java.util.Locale.US) }
    @After fun away() { dir.deleteRecursively() }

    /** With Hearth there: its look and its buttons, as it says them. */
    val hearth = HearthLink.Said("Dark", "Orange", "bottom", "A", 60)
    fun make(s: (Settings) -> Settings = { it }): App { Store(dir).save(s(Settings(setupDone = true, tourDone = true, confirmLetter = "A", autoUpdate = false))); app = App(device, Store(dir), dir, keeper, io, sounds = sounds, wallpaper = Wallpaper(File(dir, "wallpaper")) { f -> val b = android.graphics.BitmapFactory.decodeFile(f.path)!!; val (w, h) = Wallpaper.fit(b.width, b.height); Bitmap.createScaledBitmap(b, w, h, true) }); return app }
    fun open(s: (Settings) -> Settings = { it }, splash: Float? = null, before: (App) -> Unit = {}) { make(s); before(app); app.start(); app.back(); show { Root(app, splash) } }
    fun show(f: @androidx.compose.runtime.Composable () -> Unit) { rule.setContent { CompositionLocalProvider(LocalClock provides ("21:47" to 82), LocalNow provides NOW) { f() } }; settle() }
    fun settle(ms: Long = 300) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms)); rule.mainClock.advanceTimeBy(ms); rule.waitForIdle() }
    fun on(f: (App) -> Unit) { rule.runOnUiThread { f(app) }; settle() }
    fun press(vararg b: Btn) { b.forEach { x -> rule.runOnUiThread { app.press(x) }; settle(60) } }
    fun shot(name: String) { settle(); rule.onRoot().captureRoboImage("build/screens/$name.png") }
    /** A real camera cutout, as Android reports it: [high] pixels at the top, the camera from [left] to [right]. Both ways to ask for it answer. */
    fun cutout(view: android.view.View, high: Int, left: Int, right: Int) { rule.runOnUiThread {
        val none = android.graphics.Insets.NONE; val c = android.view.DisplayCutout(android.graphics.Insets.of(0, high, 0, 0), null, android.graphics.Rect(left, 0, right, high), null, null)
        val i = android.view.WindowInsets.Builder().setInsets(android.view.WindowInsets.Type.statusBars(), none).setInsets(android.view.WindowInsets.Type.displayCutout(), android.graphics.Insets.of(0, high, 0, 0)).setDisplayCutout(c).build()
        val root = view.rootView.parent; root.javaClass.getDeclaredField("mLastWindowInsets").apply { isAccessible = true }.set(root, i); view.dispatchApplyWindowInsets(i) }; settle(400) }
    val at get() = app.top!!.focus.at
    val u get() = RuntimeEnvironment.getApplication().resources.displayMetrics.let { unit(it.widthPixels.toFloat(), it.heightPixels.toFloat(), it.density) }

    val art by lazy { scene(640, 360) }
    fun game(title: String = "Lantern Valley", cover: Boolean = true, play: Boolean = true) = Game("1", title, "snes", NOW - 92 * 60_000, if (cover) scene(240, 360) else null, art, listOf("com.retroarch.aarch64"), if (play) android.app.PendingIntent.getActivity(RuntimeEnvironment.getApplication(), 0, android.content.Intent("x"), android.app.PendingIntent.FLAG_IMMUTABLE) else null)
}
