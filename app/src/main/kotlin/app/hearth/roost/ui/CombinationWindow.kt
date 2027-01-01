package app.hearth.roost.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import app.hearth.roost.LockModel
import app.hearth.roost.firelight.*
import app.hearth.roost.guard.Combination
import app.hearth.roost.guard.Place
import kotlinx.coroutines.isActive

/**
 * Setting, changing or removing the button combination. Every button belongs to the combination here. Start goes on, and B is as on the lockscreen: short it is a
 * press, held it starts over, and held with nothing entered it leaves. Select leaves too.
 */
class CombinationWindow(app: App, private val job: Job, private val then: (Boolean) -> Unit = {}) : Window(app, "") {
    enum class Job { SET, CHANGE, REMOVE }
    private enum class Step { OLD, FIRST, AGAIN }
    private var step by mutableStateOf(if (job == Job.SET) Step.FIRST else Step.OLD)
    private var n by mutableIntStateOf(0); private var note by mutableStateOf<String?>(null); private var busy by mutableStateOf(false)
    private val now = ArrayList<Place>(); private var first = emptyList<Place>(); private val c get() = app.keeper.combination
    /** How far B is held, from 0 to 1. */
    var share by mutableFloatStateOf(0f); private set
    private var holding by mutableStateOf(false)
    /** A B that is down: whether it is a press is only known when it comes up. */
    private var waiting: Place? = null
    init { app.entering = { p -> if (!busy) { if (p == null) finish() else down(p) } }; app.letGo = { p -> if (p == waiting) { waiting = null; holding = false; if (!busy) add(p) } } }

    private fun down(p: Place) { if (app.role(p) == Btn.B) { waiting = p; hold(true) } else { waiting?.let { waiting = null; holding = false; add(it) }; if (!busy) add(p) } }
    private fun hold(on: Boolean) { if (on) share = 0f; holding = on }
    /** The time goes on by [ms]: the ring fills or empties. */
    fun step(ms: Long) {
        share = (share + if (holding) ms / LockModel.FULL_MS else -ms / LockModel.EMPTY_MS).coerceIn(0f, 1f)
        if (!holding || share < 1f) return
        holding = false; waiting = null; share = 0f; app.sounds.back(); if (n == 0) back() else again(null)
    }
    private fun again(why: String?) { now.clear(); n = 0; note = why; if (why != null) app.chime() }
    private fun add(p: Place) {
        val most = if (step == Step.OLD) c.length else Combination.LONGEST
        if (now.size >= most) return
        now += p; n = now.size; note = null; if (step == Step.OLD && n == most) old()
    }
    private fun old() { busy = true; val l = now.toList(); app.work({ c.right(l) }) { ok -> busy = false
        if (!ok) again("That was not it") else if (job == Job.REMOVE) { app.work({ c.remove() }) { app.combinationChanged(); end(true); app.say("Combination removed") } } else { step = Step.FIRST; again(null) } } }
    /** Only from four presses on is there something to confirm: before that Start does nothing, and nothing says it would. */
    private val ready get() = step != Step.OLD && n >= Combination.SHORTEST
    private fun finish() { waiting = null; holding = false; when (step) {
        Step.OLD -> {}
        Step.FIRST -> if (ready) { first = now.toList(); step = Step.AGAIN; again(null); app.sounds.select() }
        Step.AGAIN -> if (ready) { if (now != first) { step = Step.FIRST; again("The two were not the same. Start again") } else { busy = true; app.sounds.answered(); app.work({ c.save(first) }) { app.combinationChanged(); end(true); app.say("Combination set") } } }
    } }
    private fun end(ok: Boolean) { app.entering = null; app.letGo = null; app.close(this); then(ok) }

    /** What to do next, right under the embers. */
    private val next: String get() = note ?: when (step) {
        Step.OLD -> "Each press lights an ember"
        Step.FIRST -> if (n == 0) "Each press lights an ember" else if (n < Combination.SHORTEST) "At least ${Combination.SHORTEST - n} more" else "Press Start to confirm"
        Step.AGAIN -> if (!ready) "Enter the same buttons" else "Press Start to save" }
    /** The focus stands nowhere here: every button is a press of the combination. A finger still has Cancel and Done. */
    override fun exists(id: String) = false; override fun home() = ""
    override val hints get() = listOfNotNull(Hint(Btn.B, if (n == 0) LEAVE else OVER), if (ready) Hint(Btn.START, if (step == Step.AGAIN) "Save" else "Confirm") else null)
    override fun press(id: String) {}
    override fun move(dir: Btn) = false
    override fun button(b: Btn): Boolean { if (b == Btn.SELECT) { app.sounds.back(); back() } else if (b == Btn.START) finish() else return false; return true }
    override fun back(): Boolean { end(false); return true }
    /** The bar, with the ring round B while it is held. */
    @Composable fun Bar(list: List<FireHint>) = FireBottomBar(app.pal, list.map { h -> if (holds(h)) h.copy(onHold = { hold(true) }, onLet = { hold(false) }, onClick = null) else h }, side = app.side, item = { h ->
        if (holds(h)) FireHoldHint(h, { share }, app.pal) else FireHintItem(h, app.pal) })
    @Composable override fun Draw() {
        val runs = holding || share > 0f
        LaunchedEffect(runs) { if (!runs) return@LaunchedEffect; var last = -1L; while (isActive) withFrameNanos { t -> if (last >= 0) step(((t - last) / 1_000_000).coerceIn(0, 1000)); last = t } }
        val b = app.letter(Btn.B)
        Card(when (step) { Step.OLD -> "Your combination"; Step.FIRST -> if (job == Job.CHANGE) "Your new combination" else "Set a combination"; Step.AGAIN -> "Once more" },
            when (step) { Step.OLD -> "Enter it to ${if (job == Job.REMOVE) "remove" else "change"} it. Hold $b to start over."; Step.FIRST -> "Press four to eight buttons: D-pad, letters, L1, R1, L2, R2. Then press Start to confirm. Hold $b to start over or leave."; Step.AGAIN -> "Enter the same again, then press Start to save it. Hold $b to start over." }, content = {
                Column(Modifier.fillMaxWidth().padding(vertical = FireSpec.EDGE), Arrangement.spacedBy(FireSpec.EDGE), Alignment.CenterHorizontally) {
                    FirePressEmbers(n, if (step == Step.OLD) c.length else Combination.LONGEST, app.pal)
                    Txt(next, FireType.BODY, if (note != null || ready) app.pal.text else app.pal.sub)
                }
            }) {
            FireButton("Cancel", app.pal, false, Modifier.tapOnly(app) { app.sounds.back(); back() }, FireButtonStyle.Quiet, animate = app.animate)
            if (step != Step.OLD) FireButton(if (step == Step.AGAIN) "Save" else "Confirm", app.pal, false, if (ready) Modifier.tapOnly(app) { finish() } else Modifier.alpha(OFF), FireButtonStyle.Accent, animate = app.animate)
        }
    }
    private fun holds(h: FireHint) = h.label == LEAVE || h.label == OVER
    private companion object { /** A button that can't be pressed now. */ const val OFF = 0.4f; const val LEAVE = "Hold to leave"; const val OVER = "Hold to start over" }
}
