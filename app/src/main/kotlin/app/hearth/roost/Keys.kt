package app.hearth.roost

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import app.hearth.roost.guard.Place
import app.hearth.roost.ui.App
import app.hearth.roost.ui.Btn
import app.hearth.roost.ui.Layer
import kotlin.math.abs

/**
 * Roost closes when B is let go, not when it goes down: else the app behind it would get the rest of the press and take it for one of its own. Only a press that began on the page that closes
 * counts. One that Android cancels, or that goes on while something else comes to the front, closes nothing.
 */
class Leaving(private val app: App) {
    private var on: Layer? = null; private var key = 0
    /** B goes down. True: nothing happens before it is let go. */
    fun down(code: Int): Boolean { on = app.top?.takeIf { it.leaves && !app.splash }; key = code; return on != null }
    fun up(code: Int, canceled: Boolean) { val l = on ?: return; if (code != key) return; on = null; if (!canceled && app.top === l && l.leaves && !app.splash) app.press(Btn.B) }
    fun forget() { on = null }
}

/** The controller's buttons by their place, whichever way the device sends them: as keys, the D-pad as a small stick, L2 and R2 as triggers. */
class Keys(private val down: (Place, Long) -> Unit, private val up: (Place) -> Unit) {
    companion object { fun place(code: Int): Place? = when (code) {
        KeyEvent.KEYCODE_BUTTON_A -> Place.SOUTH; KeyEvent.KEYCODE_BUTTON_B -> Place.EAST; KeyEvent.KEYCODE_BUTTON_X -> Place.WEST; KeyEvent.KEYCODE_BUTTON_Y -> Place.NORTH
        KeyEvent.KEYCODE_DPAD_UP -> Place.UP; KeyEvent.KEYCODE_DPAD_DOWN -> Place.DOWN; KeyEvent.KEYCODE_DPAD_LEFT -> Place.LEFT; KeyEvent.KEYCODE_DPAD_RIGHT -> Place.RIGHT
        KeyEvent.KEYCODE_BUTTON_L1 -> Place.L1; KeyEvent.KEYCODE_BUTTON_R1 -> Place.R1; KeyEvent.KEYCODE_BUTTON_L2 -> Place.L2; KeyEvent.KEYCODE_BUTTON_R2 -> Place.R2
        else -> null
    } }
    /** What the axes hold down right now, and which triggers were seen as keys: one press never counts twice. */
    private val axes = HashSet<Place>(); private val asKeys = HashSet<Place>()

    /** True when the key was one of these buttons. Repeats of a held button are swallowed. */
    fun key(e: KeyEvent): Boolean {
        val p = place(e.keyCode) ?: return false
        if (e.action == KeyEvent.ACTION_DOWN) { if (e.repeatCount == 0 && p !in axes) { if (asKeys.add(p)) down(p, e.downTime) } } else if (e.action == KeyEvent.ACTION_UP && asKeys.remove(p)) up(p)
        return true
    }
    fun motion(e: MotionEvent): Boolean {
        if (e.source and InputDevice.SOURCE_JOYSTICK != InputDevice.SOURCE_JOYSTICK || e.actionMasked != MotionEvent.ACTION_MOVE) return false
        val x = e.getAxisValue(MotionEvent.AXIS_HAT_X); val y = e.getAxisValue(MotionEvent.AXIS_HAT_Y)
        set(Place.LEFT, x, e, x < -0.5f); set(Place.RIGHT, x, e, x > 0.5f); set(Place.UP, y, e, y < -0.5f); set(Place.DOWN, y, e, y > 0.5f)
        trigger(Place.L2, maxOf(e.getAxisValue(MotionEvent.AXIS_LTRIGGER), e.getAxisValue(MotionEvent.AXIS_BRAKE)), e); trigger(Place.R2, maxOf(e.getAxisValue(MotionEvent.AXIS_RTRIGGER), e.getAxisValue(MotionEvent.AXIS_GAS)), e)
        return true
    }
    private fun trigger(p: Place, v: Float, e: MotionEvent) = set(p, v, e, abs(v) > if (p in axes) 0.3f else 0.6f)
    private fun set(p: Place, v: Float, e: MotionEvent, on: Boolean) { if (on == p in axes) return; if (on) { axes += p; if (p !in asKeys) down(p, e.eventTime) } else { axes -= p; if (p !in asKeys) up(p) } }
    fun clear() { axes.clear(); asKeys.clear() }
}
