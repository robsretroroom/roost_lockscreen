package app.hearth.roost.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.hearth.roost.BuildConfig
import app.hearth.roost.firelight.*

/** A window over the screen. Its buttons are "b:0", "b:1" and so on. */
abstract class Window(app: App, first: String) : Layer(app, first) {
    override val over = true
    override val hints get() = listOf(Hint(Btn.A, "Select"), Hint(Btn.B, "Back"))
    /** What stands above the buttons, when there is more of it than room. */
    private val inner = ScrollState(0)
    /** Up and down go from one item to the next; where there is none, they scroll what stands above the buttons. */
    override fun move(dir: Btn): Boolean = super.move(dir) || (dir == Btn.UP || dir == Btn.DOWN) && inner.by(if (dir == Btn.UP) -120f else 120f)
    /** The buttons always keep their full height. [gives]: the content gives way and scrolls when there isn't room for all of it. */
    @Composable protected fun Card(title: String, text: String? = null, content: (@Composable ColumnScope.() -> Unit)? = null, bare: Boolean = false, gives: Boolean = true, buttons: @Composable RowScope.() -> Unit) =
        Middle { FireDialogCard(title, app.pal, text = text, buttonsTop = if (bare) 0.dp else 24.dp, content = content?.let { c -> if (gives) ({ Giving(inner, c) }) else c }, buttons = buttons) }
}

/** The part of a window that gives way to its buttons. */
@Composable fun ColumnScope.Giving(sc: ScrollState, content: @Composable ColumnScope.() -> Unit) = Column(Modifier.weight(1f, false).wider().fireListFade(sc).verticalScroll(sc).padding(horizontal = FireSpec.EDGE), content = content)

/** A window in the middle. Android's click areas stay outside of it: with one around it Compose would crash. */
@Composable fun Middle(content: @Composable () -> Unit) = Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }

/** An answer to a question. [main]: the one with the accent. Every other one leads back, and sounds like it. */
class Act(val word: String, val main: Boolean = false, val danger: Boolean = false, val run: () -> Unit = {})

open class Question(app: App, private val title: String, private val text: String?, private val acts: List<Act>, private val start: Int = acts.lastIndex, private val content: (@Composable ColumnScope.() -> Unit)? = null) : Window(app, "b:$start") {
    override fun exists(id: String) = id.startsWith("b:") && id.drop(2).toInt() in acts.indices
    override fun home() = "b:$start"
    override fun press(id: String) { val a = acts[id.drop(2).toInt()]; if (!a.main && !a.danger) app.sounds.back(); app.close(this); a.run() }
    @Composable override fun Draw() = Card(title, text, content) {
        // too many for one row on a narrow screen: the row wraps
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(FireDialogSpec.BUTTON_GAP, Alignment.End), verticalArrangement = Arrangement.spacedBy(FireDialogSpec.BUTTON_GAP)) {
            acts.forEachIndexed { i, a -> Pill(this@Question, "b:$i", a.word, style = if (a.danger) FireButtonStyle.Danger else if (a.main) FireButtonStyle.Accent else FireButtonStyle.Quiet) }
        }
    }
}

/** A list to choose from: "c:0", "c:1" and so on. */
class Choose(app: App, private val title: String, private val words: List<String>, private val now: Int, private val subs: List<String>? = null, private val pick: (Int) -> Unit) : Window(app, "c:" + now.coerceAtLeast(0)) {
    override fun exists(id: String) = id.startsWith("c:") && id.drop(2).toInt() in words.indices
    override fun home() = "c:0"
    override fun press(id: String) { app.close(this); pick(id.drop(2).toInt()) }
    override fun move(dir: Btn): Boolean { settle(); val i = focus.at.drop(2).toInt() + (if (dir == Btn.UP) -1 else if (dir == Btn.DOWN) 1 else return false); if (i !in words.indices) return false; focus.at = "c:$i"; return true }
    @Composable override fun Draw() {
        val sc = rememberScrollState()
        Middle { FireDialogCard(title, app.pal, buttonsTop = 0.dp, content = {
            Giving(sc) { Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                words.forEachIndexed { i, w ->
                    Box(Modifier.follow(this@Choose, "c:$i")) { FireRow(w, app.pal, lit("c:$i"), Modifier.item(this@Choose, "c:$i", w), sub = subs?.getOrNull(i), ember = if (now >= 0) i == now else null, animate = app.animate) } }
            } }
        }) {} }
    }
}

class UpdateQuestion(app: App) : Window(app, "yes") {
    override fun exists(id: String) = id == "yes" || id == "no"; override fun home() = "yes"
    override fun press(id: String) { app.close(this); if (id == "yes") app.updates.download() else app.sounds.back() }
    @Composable override fun Draw() = Middle { FireUpdateDialog(app.updates.state, fireUpdateNotes(app.updates.release?.notes.orEmpty()), app.pal, laterFocused = lit("no"), updateFocused = lit("yes"), laterModifier = Modifier.item(this@UpdateQuestion, "no", "Later"), updateModifier = Modifier.item(this@UpdateQuestion, "yes", "Update"), animate = app.animate) }
}
class ChangesWindow(app: App, private val log: String) : Window(app, "ok") {
    private val scroll = androidx.compose.foundation.ScrollState(0)
    override val hints get() = listOf(Hint(Btn.A, "Close"))
    override fun exists(id: String) = id == "ok"; override fun home() = "ok"; override fun press(id: String) { app.sounds.back(); app.close(this) }
    override fun move(dir: Btn): Boolean { if (dir != Btn.UP && dir != Btn.DOWN) return false; if (if (dir == Btn.UP) !scroll.canScrollBackward else !scroll.canScrollForward) return false; scroll.dispatchRawDelta(if (dir == Btn.UP) -120f else 120f); return true }
    @Composable override fun Draw() = Middle { FireChangesDialog("Roost", app.version, Updates.changes(log, app.version)?.let { fireUpdateNotes(it, 12) }, app.pal, name = BuildConfig.UPDATE_NAME, closeFocused = lit("ok"), closeModifier = Modifier.item(this@ChangesWindow, "ok", "Close"), animate = app.animate, scroll = scroll) }
}
