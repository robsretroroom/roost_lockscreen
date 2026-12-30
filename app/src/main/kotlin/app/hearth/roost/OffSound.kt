package app.hearth.roost

import app.hearth.roost.guard.Root
import java.util.concurrent.Executor

/**
 * The sound when the power button turns the screen off. Android says that the screen went off, but only root can ask why. Locking never waits
 * for any of this: [own] is a thread of its own, [root] a root session of its own, and whatever goes wrong in here ends in here.
 * [wanted]: Roost is on, and so are the interface sounds. [play] is told on [own] and goes to the main thread by itself.
 */
class OffSound(private val root: Root, private val own: Executor, private val wanted: () -> Boolean, private val now: () -> Long, private val note: (String) -> Unit, private val play: () -> Unit) {
    /** The screen has just gone off. Called after everything that locks is on its way. */
    fun went() { runCatching {
        if (!wanted()) return
        val at = now()
        own.execute { runCatching {
            val why = root.sleepReason()
            when {
                why == null -> note("Android doesn’t say why the screen went off: no sound")
                why != BUTTON -> note("The screen went off by itself ($why): no sound")
                now() - at > LATE_MS -> note("The power button turned the screen off, but Android said so too late for the sound")
                else -> { note("The power button turned the screen off"); play() }
            }
        } }
    } }
    /** Opens the session beforehand, so the first press doesn't wait for Magisk. */
    fun warm() { runCatching { own.execute { runCatching { root.there() } } } }

    companion object {
        /** Android's own word for it, PowerManager.sleepReasonToString. */
        const val BUTTON = "power_button"
        /** Later than this it no longer sounds like an answer to the press. */
        const val LATE_MS = 1500L
    }
}
