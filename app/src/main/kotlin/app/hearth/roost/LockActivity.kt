package app.hearth.roost

import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import app.hearth.roost.firelight.FireController
import app.hearth.roost.firelight.FireSounds
import app.hearth.roost.ui.LockScreen

/** The window of the lockscreen. It has a task of its own and never shows in the recent apps, so closing it leaves everything as it was. */
class LockActivity : ComponentActivity() {
    private val app get() = application as RoostApp
    private var session by mutableStateOf<Locker.Session?>(null)
    var front = false; private set
    private val keys = Keys({ p, at -> session?.model?.press(p, app.app.role(p), at) }, { p -> session?.model?.release(p) })

    override fun onCreate(b: Bundle?) {
        super.onCreate(b); overridePendingTransition()
        session = app.locker.came(this); if (session == null) { finish(); return }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).let { it.hide(WindowInsetsCompat.Type.systemBars()); it.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE }
        FireController.start(this); FireSounds.init(applicationContext); app.app.link.applySound()
        app.app.stillAndroid = android.provider.Settings.Global.getFloat(contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) { override fun handleOnBackPressed() {} })
        setContent {
            val s = session; if (s != null) key(s) { LockScreen(app.app, s.model, SystemClock::uptimeMillis) }
            LaunchedEffect(s) { withFrameNanos { }; withFrameNanos { }; app.locker.drawn(this@LockActivity) }
        }
    }
    private fun overridePendingTransition() { if (android.os.Build.VERSION.SDK_INT >= 34) { overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0); overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0) } }
    override fun onNewIntent(i: android.content.Intent) { super.onNewIntent(i); shows() }
    /** Another time it is up: a new session in the same window. */
    fun shows() { val s = app.locker.came(this); if (s == null) finish() else if (s !== session) { keys.clear(); session = s } }
    override fun onStart() { super.onStart(); if (app.locker.session == null) leave() else shows() }
    /** From here on presses count. One that began before is ignored: the button that woke the device, or one that was held all along. */
    override fun onResume() { super.onResume(); front = true; session?.model?.woke(); app.locker.returned(this) }
    /** Android says "stopped" up to ten seconds late, "paused" at once. */
    override fun onPause() { super.onPause(); front = false; app.locker.covered(this) }
    override fun onStop() { super.onStop(); app.locker.hidden(this) }
    override fun onDestroy() { app.locker.gone(this); super.onDestroy() }
    override fun onWindowFocusChanged(has: Boolean) { super.onWindowFocusChanged(has); if (!has) { keys.clear(); session?.model?.lost(); app.locker.unfocused(this) } }
    fun leave() { session = null; finishAndRemoveTask(); if (android.os.Build.VERSION.SDK_INT < 34) @Suppress("DEPRECATION") overridePendingTransition(0, 0) }

    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        FireController.onKey(e)
        if (keys.key(e)) return true
        if (e.keyCode == KeyEvent.KEYCODE_BUTTON_SELECT && e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0) session?.model?.quit()
        // the keys for the sound still work; everything else ends here
        return if (e.keyCode == KeyEvent.KEYCODE_VOLUME_UP || e.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || e.keyCode == KeyEvent.KEYCODE_VOLUME_MUTE) super.dispatchKeyEvent(e) else true
    }
    override fun dispatchGenericMotionEvent(e: MotionEvent): Boolean = keys.motion(e) || super.dispatchGenericMotionEvent(e)
}
