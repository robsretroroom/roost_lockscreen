package app.hearth.roost.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.hearth.roost.firelight.*
import app.hearth.roost.guard.Combination
import app.hearth.roost.guard.Place
import app.hearth.roost.ui.roost.RoostEmbers

/** Setting, changing or removing the button combination. Every button belongs to the combination here, only Start finishes and Select leaves. */
class CombinationWindow(app: App, private val job: Job, private val then: (Boolean) -> Unit = {}) : Window(app, "") {
    enum class Job { SET, CHANGE, REMOVE }
    private enum class Step { OLD, FIRST, AGAIN }
    private var step by mutableStateOf(if (job == Job.SET) Step.FIRST else Step.OLD)
    private var n by mutableIntStateOf(0); private var note by mutableStateOf<String?>(null); private var busy by mutableStateOf(false)
    private val now = ArrayList<Place>(); private var first = emptyList<Place>(); private val c get() = app.keeper.combination
    init { app.entering = { p -> if (!busy) { if (p == null) finish() else add(p) } } }

    private fun again(why: String?) { now.clear(); n = 0; note = why; if (why != null) app.sounds.message() }
    private fun add(p: Place) {
        val most = if (step == Step.OLD) c.length else Combination.LONGEST
        if (now.size >= most) return
        now += p; n = now.size; note = null; if (step == Step.OLD && n == most) old()
    }
    private fun old() { busy = true; val l = now.toList(); app.work({ c.right(l) }) { ok -> busy = false
        if (!ok) again("That was not it") else if (job == Job.REMOVE) { app.work({ c.remove() }) { app.combinationChanged(); end(true); app.say("Combination removed") } } else { step = Step.FIRST; again(null) } } }
    private fun finish() { when (step) {
        Step.OLD -> {}
        Step.FIRST -> if (n < Combination.SHORTEST) again("At least four presses") else { first = now.toList(); step = Step.AGAIN; again(null); app.sounds.select() }
        Step.AGAIN -> { if (now != first) { step = Step.FIRST; again("The two were not the same. Start again") } else { busy = true; app.work({ c.save(first) }) { app.combinationChanged(); end(true); app.say("Combination set") } } }
    } }
    private fun end(ok: Boolean) { app.entering = null; app.close(this); then(ok) }

    /** The focus stands nowhere here: every button is a press of the combination. A finger still has Cancel and Done. */
    override fun exists(id: String) = false; override fun home() = ""
    override val hints get() = listOfNotNull(if (step != Step.OLD) Hint(Btn.START, "Done") else null, Hint(Btn.SELECT, "Cancel"))
    override fun press(id: String) {}
    override fun move(dir: Btn) = false
    override fun button(b: Btn): Boolean { if (b == Btn.SELECT) back() else if (b == Btn.START) finish() else return false; return true }
    override fun back(): Boolean { end(false); return true }
    @Composable override fun Draw() = Card(when (step) { Step.OLD -> "Your combination"; Step.FIRST -> if (job == Job.CHANGE) "Your new combination" else "Set a combination"; Step.AGAIN -> "Once more" },
        when (step) { Step.OLD -> "Enter it to ${if (job == Job.REMOVE) "remove" else "change"} it."; Step.FIRST -> "Press four to eight buttons, then Start. D-pad, the four letters, L1, R1, L2 and R2 count."; Step.AGAIN -> "Enter the same again, then press Start." }, content = {
            Column(Modifier.fillMaxWidth().padding(vertical = FireSpec.EDGE), Arrangement.spacedBy(FireSpec.EDGE), Alignment.CenterHorizontally) {
                RoostEmbers(n, if (step == Step.OLD) c.length else Combination.LONGEST, app.pal)
                Txt(note ?: "Each press lights an ember", FireType.SMALL, if (note != null) app.pal.text else app.pal.sub)
            }
        }) {
            FireButton("Cancel", app.pal, false, Modifier.tapOnly(app) { back() }, animate = app.animate)
            if (step != Step.OLD) FireButton("Done", app.pal, false, Modifier.tapOnly(app) { finish() }, FireButtonStyle.Accent, animate = app.animate)
        }
}
