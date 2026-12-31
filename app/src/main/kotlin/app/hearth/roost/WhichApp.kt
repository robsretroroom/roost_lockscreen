package app.hearth.roost

import app.hearth.roost.guard.Open
import app.hearth.roost.guard.Root
import java.util.concurrent.Executor

/**
 * Which app was in front when the screen went off. Android has to be asked before the lockscreen comes, because after that it names Roost. It can miss: then it is asked
 * once more at once, [beside] everything that locks and in a root session of its own ([second]), so locking never waits for it. [main] brings the answer to the main thread.
 */
class WhichApp(private val first: Root, private val second: Root, private val beside: Executor, private val own: String, private val note: (String) -> Unit, private val main: (() -> Unit) -> Unit) {
    /** What was in front, for one lock: from the screen going off to unlocking, however often the screen goes off and on meanwhile. Only a known app is ever kept. */
    class Seen(@Volatile var open: Open?) { /** The second answer is still on its way. */ @Volatile var asking = false; internal set }

    /** Asks, and hands over what is known so far. After a miss [told] comes later, once, with whatever the second answer was. */
    fun ask(told: (Seen) -> Unit): Seen {
        val s = Seen(first.openBefore()); if (s.open != null) return s
        note("Can’t tell which app is open: asks again"); s.asking = true
        // by now the lockscreen may be there: Roost's own name is never an answer
        runCatching { beside.execute { val o = runCatching { second.openBefore() }.getOrNull()?.takeIf { it.app != own }; main { s.open = o; s.asking = false; told(s) } } }.onFailure { s.asking = false }
        return s
    }
    /** Opens the session beforehand, so a second question doesn't wait for Magisk. */
    fun warm() { runCatching { beside.execute { runCatching { second.there() } } } }
}
