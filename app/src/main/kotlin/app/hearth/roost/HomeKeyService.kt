package app.hearth.roost

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.os.Looper
import android.provider.Settings
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

/**
 * Swallows the real Home button while Roost is locked: Android gives no app that button, except an accessibility service. It asks for no window and no
 * event, and it only asks for the buttons at all while [hold] says so; the rest of the time not one press goes through it. While it does, every other
 * press goes straight on. When it doesn't answer, Android passes the presses on by itself after half a second, and when Roost is gone, so is this.
 */
class HomeKeyService : AccessibilityService() {
    /** Which of the buttons went down while Roost was locked: their release is swallowed too, and never the release of another. */
    private val held = HashSet<Int>()
    override fun onServiceConnected() { super.onServiceConnected(); now = this; filter() }
    override fun onUnbind(i: android.content.Intent?): Boolean { if (now === this) now = null; return super.onUnbind(i) }
    override fun onDestroy() { if (now === this) now = null; super.onDestroy() }
    override fun onAccessibilityEvent(e: AccessibilityEvent?) {}
    override fun onInterrupt() {}
    override fun onKeyEvent(e: KeyEvent): Boolean = swallow(held, e.keyCode, e.action == KeyEvent.ACTION_DOWN, e.repeatCount == 0, holds)
    private fun filter() { runCatching { serviceInfo = serviceInfo.apply { flags = if (holds) flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS else flags and AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS.inv() } } }

    companion object {
        private var now: HomeKeyService? = null
        /** Android has connected it. */
        val there get() = now != null
        var holds = false; private set
        /** On the main thread: from now on, or no longer. */
        fun hold(on: Boolean) { check(Looper.myLooper() == Looper.getMainLooper()); if (holds == on) return; holds = on; now?.filter() }

        private val KEYS = setOf(KeyEvent.KEYCODE_HOME, KeyEvent.KEYCODE_APP_SWITCH, KeyEvent.KEYCODE_ASSIST, KeyEvent.KEYCODE_ALL_APPS)
        fun swallow(held: MutableSet<Int>, code: Int, down: Boolean, first: Boolean, locked: Boolean): Boolean {
            if (code !in KEYS) return false
            if (!down) return held.remove(code)
            if (first) { if (locked) held += code else held -= code }
            return code in held
        }

        // ---- switching it on and off, beside whatever else is on ----

        private fun full(s: String) = s.indexOf('/').let { i -> if (i > 0 && s.getOrNull(i + 1) == '.') s.substring(0, i) + "/" + s.substring(0, i) + s.substring(i + 1) else s }
        /** Android's list of services, "one:two", with Roost's own in it or not. All others stay as they stand. */
        fun list(was: String?, own: String, on: Boolean): String { val l = was.orEmpty().split(':').filter { it.isNotBlank() }; return if (on) (if (l.any { full(it) == full(own) }) l else l + own).joinToString(":") else l.filter { full(it) != full(own) }.joinToString(":") }
        /** False: Roost may not change it, because it was never allowed to by root. */
        fun turn(c: Context, on: Boolean): Boolean = runCatching {
            val r = c.contentResolver; val was = Settings.Secure.getString(r, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES); val n = list(was, ComponentName(c, HomeKeyService::class.java).flattenToString(), on)
            if (n != was.orEmpty()) Settings.Secure.putString(r, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, n)
            if (on) Settings.Secure.putInt(r, Settings.Secure.ACCESSIBILITY_ENABLED, 1); true
        }.getOrDefault(false)
    }
}
