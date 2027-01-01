package app.hearth.roost

import android.graphics.Bitmap
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.hearth.roost.firelight.FireHoldSpec
import app.hearth.roost.guard.Combination
import app.hearth.roost.guard.Place
import app.hearth.roost.ui.Btn

/** What the lockscreen asks of the world around it. */
interface LockWorld {
    /** The time since the device started, without its sleep: the one Android stamps on every press. */
    fun uptime(): Long
    /** Compares a combination, away from the screen, and answers. */
    fun check(entered: List<Place>, answer: (Boolean) -> Unit)
    /** Unlocked: whatever is blocked is free from now on. */
    fun unlocked()
    /** Away with the lockscreen: what was open is there again. */
    fun leave()
    /** Asks Hearth to start the game. False: it couldn't even be asked. */
    fun play(game: Game): Boolean
    fun removeCombination()
    /** The game that was asked for didn't open: the lockscreen is there as before. */
    fun notOpened() {}
    /** Wrong tries and what is left of the ten minutes, kept so that a new start doesn't forget them. */
    fun keep(wrong: Int, left: Long)
    fun select(); fun launch(); fun message()
}

/**
 * The lockscreen, without its picture: what is held, how far, and what happens then. Everything here is on the main thread. [no]: why X must not
 * start anything, see [LastGame.why].
 */
@Stable
class LockModel(private val world: LockWorld, private val combination: Combination, val game: Game?, val glow: Bitmap?, no: NoPlay?, wrong: Int = 0, left: Long = FORGOTTEN_MS) {
    private var no by mutableStateOf(no)
    /** Which app is open was only known a moment later: the card and X follow. */
    fun follows(no: NoPlay?) { this.no = no }
    val canPlay get() = game != null && no == null
    /** A game's app is still open: the card says so. */
    val stillRunning get() = no == NoPlay.GAME_OPEN
    /** The game on the card. There is none while nobody can say what is open, or when Hearth gives no way to start it. */
    val card: Game? get() = game?.takeIf { no == null || stillRunning }
    enum class Phase { REST, COMBINATION, STARTING, DONE }
    var phase by mutableStateOf(Phase.REST); private set
    /** Which button is being held, or was the last one, by what it does: A, X or B. */
    var which by mutableStateOf(Btn.A); private set
    /** How far, from 0 to 1. */
    var share by mutableFloatStateOf(0f); private set
    var entered by mutableIntStateOf(0); private set
    val length get() = combination.length
    var note by mutableStateOf<String?>(null); private set
    var wrong by mutableIntStateOf(wrong); private set
    var left by mutableLongStateOf(left); private set
    val forgotten get() = combination.set && wrong >= TRIES
    /** Something still moves: the screen asks for the next step. */
    val moving get() = holding || share > 0f && phase != Phase.DONE && phase != Phase.STARTING

    private val presses = ArrayList<Place>(); private var checking = false
    // the screen watches it: a hold begins at nought, and only this says that something moves
    private var holding by mutableStateOf(false); private var by: Any? = null
    /** Buttons and fingers that are down and began here. */
    private val down = LinkedHashSet<Any>()
    /** A short B is a press of the combination, a long one starts over: it is only decided when it comes up. */
    private var waiting: Place? = null
    /** When the last press began, and whether it counted. Only for the tests: it doesn't say which button, and never goes into the log. */
    internal var trace = ""; private set
    private var since = world.uptime(); private var goal = Btn.A; private var sentAt = -1L; private var doneAt = -1L

    /**
     * The device woke, or the lockscreen came to the front: a button that is already down doesn't count. Android can pause and resume a window for a moment without
     * taking the buttons away; then nothing began anew, and a hold goes on.
     */
    fun woke() { if (!away) return; away = false; since = world.uptime(); trace += "; awake at $since"; if (phase == Phase.REST || phase == Phase.COMBINATION) rest() }
    private var away = true
    private fun rest() { phase = Phase.REST; clear(); share = 0f; let(); down.clear(); note = null }
    private fun clear() { presses.clear(); entered = 0; waiting = null }
    private fun let() { holding = false; by = null }

    /** [id] is the button's place, or a finger. [btn]: what it does here. [at]: when it went down, in [LockWorld.uptime]. */
    fun press(id: Any, btn: Btn?, at: Long) {
        trace = "press at $at, counts from $since" + if (id in down) ", already down" else ""
        if (at < since || id in down) return
        down += id
        when (phase) {
            Phase.REST -> if (btn == Btn.A || btn == Btn.X && canPlay) begin(id, btn)
            Phase.COMBINATION -> { if (checking) return
                if (btn == Btn.B) { waiting = id as? Place; begin(id, btn) }
                else { waiting?.let { waiting = null; let(); add(it) }; if (!checking && phase == Phase.COMBINATION) (id as? Place)?.let(::add) } }
            else -> {}
        }
    }
    private fun begin(id: Any, btn: Btn) { if (which != btn) share = 0f; which = btn; by = id; holding = true; note = null; from = share; began = world.uptime() }
    /** Where the ring stood when the hold began, and when that was: the time counts, however few frames a busy device draws. */
    private var from = 0f; private var began = 0L
    private val longEnough get() = holding && from + (world.uptime() - began) / FULL_MS >= 1f
    fun release(id: Any) {
        if (!down.remove(id)) return
        if (by == id && longEnough) { share = 1f; let(); full(); after(); return }
        if (by == id) { let(); waiting?.let { waiting = null; if (phase == Phase.COMBINATION && !checking) add(it) } }
        after()
    }
    /** The window lost the buttons: none of them is known to be down any more. */
    fun lost() { away = true; trace += "; focus lost at ${world.uptime()}"; let(); waiting = null; down.clear(); after() }

    /** The time goes on by [ms]. */
    fun step(ms: Long) {
        if (share > 0f || holding) {
            share = (share + if (holding) ms / FULL_MS else -ms / EMPTY_MS).coerceIn(0f, 1f)
            if (holding && share >= 1f) { let(); full() }
        }
        val now = world.uptime()
        if (phase == Phase.STARTING && sentAt >= 0 && now - sentAt > OPENS_MS) notOpened()
        // a button whose release never came must not keep the lockscreen there
        if (doneAt >= 0 && now - doneAt > RELEASE_MS && down.isNotEmpty()) { down.clear(); after() }
    }
    private fun full() { when (which) {
        Btn.B -> { waiting = null; share = 0f; if (presses.isEmpty()) phase = Phase.REST else clear() }
        else -> { goal = which; if (combination.set) { phase = Phase.COMBINATION; clear(); share = 0f } else finish() }
    } }
    /** Select: away from the combination, back to the lockscreen. It never unlocks. */
    fun quit() { if (phase != Phase.COMBINATION || checking) return; let(); waiting = null; share = 0f; clear(); note = null; phase = Phase.REST }
    private fun add(p: Place) {
        presses += p; entered = presses.size; note = null; if (presses.size < length) return
        checking = true
        world.check(presses.toList()) { ok -> checking = false; if (phase == Phase.COMBINATION) { if (ok) { wrong = 0; left = FORGOTTEN_MS; world.keep(0, left); finish() } else { clear(); wrong++; world.keep(wrong, left); note = "That was not it"; world.message() } } }
    }
    private fun finish() { share = 1f; which = goal; clear(); doneAt = world.uptime(); if (goal == Btn.X && game != null) { phase = Phase.STARTING; world.launch() } else { phase = Phase.DONE; world.select(); world.unlocked() }; after() }
    /** The press that unlocked never reaches the game behind: only when everything is let go does the lockscreen leave, or Hearth start the game. */
    private fun after() {
        if (doneAt < 0 || down.isNotEmpty()) return
        doneAt = -1
        if (phase == Phase.DONE) world.leave() else if (phase == Phase.STARTING) { if (world.play(game!!)) sentAt = world.uptime() else sentAt = world.uptime() - OPENS_MS }
    }
    /** The game is on its way to the front: the picture stays as it is until it shows. */
    var started by mutableStateOf(false); private set
    /** Something covers the lockscreen while the game starts: that is the game, or Hearth on the way to it. */
    fun covered(): Boolean { if (phase != Phase.STARTING || sentAt < 0) return false; started = true; phase = Phase.DONE; sentAt = -1; return true }
    /** The card has reached the middle of the screen: only from then on may the picture go. */
    var arrived = false; private set
    fun arrives() { if (phase == Phase.STARTING || started) arrived = true }
    /** The game is there: whatever was blocked is free. */
    fun opened() { world.unlocked() }
    /** Nothing came, or what came is gone again: back to the lockscreen, which says so. */
    fun notOpened() { sentAt = -1; started = false; arrived = false; rest(); since = world.uptime(); note = "The game didn’t open"; world.message(); world.notOpened() }

    /** One second of the ten minutes, only while the screen is on and shows the lockscreen. */
    fun second(ms: Long = 1000) {
        if (!forgotten || phase == Phase.DONE || phase == Phase.STARTING) return
        left = (left - ms).coerceAtLeast(0); if (left % 10_000 < ms) world.keep(wrong, left)
        if (left > 0) return
        wrong = 0; left = FORGOTTEN_MS; world.keep(0, left); world.removeCombination(); goal = Btn.A; finish()
    }

    companion object {
        const val FULL_MS = FireHoldSpec.FILL_MS.toFloat(); const val EMPTY_MS = FireHoldSpec.EMPTY_MS.toFloat(); const val OPENS_MS = 2500L; const val RELEASE_MS = 3000L
        const val TRIES = 5; const val FORGOTTEN_MS = 600_000L
    }
}
