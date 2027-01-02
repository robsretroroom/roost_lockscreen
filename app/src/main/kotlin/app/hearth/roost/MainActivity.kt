package app.hearth.roost

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import app.hearth.roost.firelight.FireController
import app.hearth.roost.firelight.FireMode
import app.hearth.roost.firelight.FireSound
import app.hearth.roost.firelight.FireSounds
import app.hearth.roost.ui.*
import kotlinx.coroutines.flow.collectLatest

/** The one window: turns keys, sticks and what Android says into Roost's own words. */
class MainActivity : ComponentActivity() {
    private lateinit var app: App
    private val device get() = (application as RoostApp).device
    private val h = Handler(Looper.getMainLooper())
    // Android's own picker: Roost needs no permission and only ever sees the one picture
    private var picked: ((java.io.InputStream?) -> Unit)? = null
    private val picker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { u -> val f = picked; picked = null; if (u != null) f?.invoke(runCatching { contentResolver.openInputStream(u) }.getOrNull()) }
    private val notes = registerForActivityResult(ActivityResultContracts.RequestPermission()) { app.back() }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        app = (application as RoostApp).app; device.window = this; device.askNotes = { notes.launch(android.Manifest.permission.POST_NOTIFICATIONS) }
        device.pick = { f -> picked = f; runCatching { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) } }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).let { it.hide(WindowInsetsCompat.Type.systemBars()); it.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE }
        FireController.start(this); FireSounds.init(applicationContext, if (app.s.setupDone) null else FireSound.SplashRoost)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) { override fun handleOnBackPressed() { if (app.splash) app.endSplash() else app.touch { app.sounds.back(); app.top?.back() } } })
        if (app.stack.isEmpty()) app.start(Crash.take(application))
        app.link.applySound()
        setContent {
            Root(app)
            // Android's start screen follows the theme for the next start
            LaunchedEffect(Unit) { snapshotFlow { if (!app.following && app.s.theme == "Follow system") null else app.pal.mode }.collectLatest { m -> runCatching { splashScreen.setSplashScreenTheme(when (m) { null -> R.style.Theme_Roost_StartFollow; FireMode.Light -> R.style.Theme_Roost_StartLight; FireMode.Amoled -> R.style.Theme_Roost_StartAmoled; else -> R.style.Theme_Roost }) } } }
        }
    }
    override fun onResume() { super.onResume(); app.onScreen(true); (application as RoostApp).recents(); app.stillAndroid = android.provider.Settings.Global.getFloat(contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f; app.link.ask(applicationContext); app.back() }
    /** From here on something else is in front: another app, Android's page or the lockscreen. */
    override fun onPause() { super.onPause(); leaving.forget(); app.onScreen(false) }
    override fun onDestroy() { if (device.window === this) { device.window = null; device.askNotes = null; device.pick = null }; super.onDestroy() }

    override fun dispatchTouchEvent(e: MotionEvent): Boolean { if (e.actionMasked == MotionEvent.ACTION_DOWN) app.touched = true; return super.dispatchTouchEvent(e) }

    // ---- keys ----

    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        FireController.onKey(e)
        val c = e.keyCode; val down = e.action == KeyEvent.ACTION_DOWN; val first = e.repeatCount == 0
        if (e.action == KeyEvent.ACTION_UP) leaving.up(c, e.isCanceled)
        val learn = app.learning
        if (learn != null && (c == KeyEvent.KEYCODE_BUTTON_A || c == KeyEvent.KEYCODE_BUTTON_B)) { if (down && first) { app.touched = false; learn(c == KeyEvent.KEYCODE_BUTTON_B) }; return true }
        // the combination takes every button by its place; Start ends it
        if (app.entering != null) { if (c == KeyEvent.KEYCODE_BUTTON_START || c == KeyEvent.KEYCODE_ENTER) { if (down && first) app.entering?.invoke(null); return true }; if (places.key(e)) return true } else places.clear()
        val flip = app.letters.confirmIsB
        val b = when (c) {
            KeyEvent.KEYCODE_BUTTON_A -> if (flip) Btn.B else Btn.A; KeyEvent.KEYCODE_BUTTON_B -> if (flip) Btn.A else Btn.B
            KeyEvent.KEYCODE_BUTTON_X -> if (flip) Btn.Y else Btn.X; KeyEvent.KEYCODE_BUTTON_Y -> if (flip) Btn.X else Btn.Y
            KeyEvent.KEYCODE_BUTTON_L1 -> Btn.L1; KeyEvent.KEYCODE_BUTTON_R1 -> Btn.R1; KeyEvent.KEYCODE_BUTTON_L2 -> Btn.L2; KeyEvent.KEYCODE_BUTTON_R2 -> Btn.R2
            KeyEvent.KEYCODE_BUTTON_THUMBL -> Btn.L3; KeyEvent.KEYCODE_BUTTON_THUMBR -> Btn.R3; KeyEvent.KEYCODE_BUTTON_START, KeyEvent.KEYCODE_MENU -> Btn.START; KeyEvent.KEYCODE_BUTTON_SELECT -> Btn.SELECT
            KeyEvent.KEYCODE_DPAD_UP -> Btn.UP; KeyEvent.KEYCODE_DPAD_DOWN -> Btn.DOWN; KeyEvent.KEYCODE_DPAD_LEFT -> Btn.LEFT; KeyEvent.KEYCODE_DPAD_RIGHT -> Btn.RIGHT
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> Btn.A; KeyEvent.KEYCODE_ESCAPE -> Btn.B
            else -> null
        }
        if (b == null) return super.dispatchKeyEvent(e)
        when {
            b == Btn.A -> if (down && first) { app.touched = false; app.press(b) }
            b == Btn.B -> if (down && first && !leaving.down(c)) app.press(b)
            b.isDir -> if (down) app.press(b, !first)
            down && first -> if (b != Btn.L2 && b != Btn.R2 || !pulled) app.press(b)
        }
        return true
    }
    private val leaving by lazy { Leaving(app) }
    /** The buttons by their place, while a combination is entered. */
    private val places = Keys({ p, _ -> app.entering?.invoke(p) }, { p -> app.letGo?.invoke(p) })

    // the sticks and the arrows of controllers that send them as a stick; L2 and R2 as triggers
    private var way: Btn? = null; private var pulled = false
    private val again = object : Runnable { override fun run() { val w = way ?: return; app.press(w, true); h.postDelayed(this, 95) } }
    override fun dispatchGenericMotionEvent(e: MotionEvent): Boolean {
        if (e.source and InputDevice.SOURCE_JOYSTICK != InputDevice.SOURCE_JOYSTICK || e.action != MotionEvent.ACTION_MOVE) return super.dispatchGenericMotionEvent(e)
        if (app.entering != null) return places.motion(e)
        fun a(x: Int) = e.getAxisValue(x)
        val hx = a(MotionEvent.AXIS_HAT_X); val hy = a(MotionEvent.AXIS_HAT_Y); val x = if (hx != 0f || hy != 0f) hx else a(MotionEvent.AXIS_X); val y = if (hx != 0f || hy != 0f) hy else a(MotionEvent.AXIS_Y)
        val far = maxOf(kotlin.math.abs(x), kotlin.math.abs(y)); val on = far > if (way == null) 0.6f else 0.4f
        val w = if (!on) null else if (kotlin.math.abs(x) > kotlin.math.abs(y)) (if (x < 0) Btn.LEFT else Btn.RIGHT) else if (y < 0) Btn.UP else Btn.DOWN
        if (w != way) { way = w; h.removeCallbacks(again); if (w != null) { FireControllerSeen(e); app.press(w); h.postDelayed(again, 400) } }
        val l = maxOf(a(MotionEvent.AXIS_LTRIGGER), a(MotionEvent.AXIS_BRAKE)); val r = maxOf(a(MotionEvent.AXIS_RTRIGGER), a(MotionEvent.AXIS_GAS)); val p = maxOf(l, r) > if (pulled) 0.3f else 0.6f
        if (p != pulled) { pulled = p; if (p) app.press(if (l >= r) Btn.L2 else Btn.R2) }
        return true
    }
    /** A stick tells the kit too that a controller is in use. */
    private fun FireControllerSeen(e: MotionEvent) = FireController.onKey(KeyEvent(e.eventTime, e.eventTime, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_THUMBL, 0, 0, e.deviceId, 0, 0, InputDevice.SOURCE_GAMEPAD))
}
