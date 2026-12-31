package app.hearth.roost.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import app.hearth.roost.firelight.*

/** After the setup, by itself and once. */
fun App.tourWhenNew() { if (s.setupDone && !s.tourDone && !splash && screen !is SetupScreen && overlays.isEmpty()) startTour() }
fun App.startTour() { goHome(); change { it.copy(tourDone = true) }; show(Tour(this)) }

/** Five short steps: how to unlock, and what is where in the settings. */
@Stable
class Tour(app: App) : Layer(app, "next") {
    var step by mutableIntStateOf(0); private set
    override val over = true
    private val names = listOf("How to unlock", "Your lockscreen", "Button combination", "Together with Hearth", "When something is wrong")
    private val keys get() = app.showsHints
    private fun text(i: Int) = when (i) {
        0 -> "Next time your device wakes, the rooster is there. Hold ${app.letter(Btn.A)} until the ring is full. Hold ${app.letter(Btn.X)} to go back to your last game."
        1 -> "Turn Roost on or off, choose words or numbers for the time, and try it any time."
        2 -> if (app.hasCombination) "Asks for your buttons before it unlocks." else "Off for now. It keeps casual users out."
        3 -> if (app.link.there) "Roost can take over Hearth’s look, its buttons and its volume." else "With Hearth on the device, Roost shows your last game and can take over its look."
        else -> "System shows what Roost may do, and has a log you can copy. If Roost ever fails, it turns itself off and brings Android’s lockscreen back." }
    override fun exists(id: String) = id == "next" || id == "back" && step > 0 || id == "skip" && step < 4 && !keys
    override fun home() = "next"
    override val hints get() = listOfNotNull(Hint(Btn.A, if (step < 4) "Next" else "Finish"), if (step > 0) Hint(Btn.B, "Back") else null, if (step < 4) Hint(Btn.START, "Skip tour") else null)
    private fun end() { app.close(this); app.screen?.let { it.focus.at = it.home() } }
    override fun press(id: String) { when (id) { "back" -> { app.sounds.back(); step-- }; "skip" -> end(); else -> if (step < 4) step++ else end() }; focus.at = "next" }
    override fun back(): Boolean { if (step > 0) { step--; focus.at = "next" } else end(); return true }
    override fun button(b: Btn): Boolean { if (b != Btn.START) return false; end(); return true }

    /** The card this step speaks of. The first step speaks of the device itself: it has none. */
    internal fun items(density: Float): List<Pair<Rect, Float>> { val c = listOf(null, 0, 1, 2, 5)[step] ?: return emptyList(); return listOfNotNull(app.screen?.focus?.places?.get("card:$c")).map { it to FireSpec.TILE_RADIUS.value * density } }

    @Composable override fun Draw() { val pal = app.pal; val d = LocalDensity.current.density; val m = with(LocalDensity.current) { FireTourSpec.HOLE.toPx() }
        // the card may have to scroll into view first; the frame goes along
        LaunchedEffect(step) { listOf(null, 0, 1, 2, 5)[step]?.let { app.screen?.focus?.at = "card:$it" } }
        val stamp = (app.screen?.focus?.stamp ?: 0); val l = remember(step, stamp) { items(d) }
        val holes = l.map { (r, _) -> Rect(r.left - m, r.top - m, r.right + m, r.bottom + m) }
        FireTourVeil(pal, l.map { it.first }, holes, l.map { it.second })
        val around = if (holes.isEmpty()) null else Rect(holes.minOf { it.left }, holes.minOf { it.top }, holes.maxOf { it.right }, holes.maxOf { it.bottom })
        Layout({ FireTourCard(names[step], text(step), step, 5, pal, Modifier.widthIn(max = FireTourSpec.CARD_WIDTH)) {
            if (step > 0) Pill(this@Tour, "back", "Back", style = FireButtonStyle.Quiet); if (exists("skip")) Pill(this@Tour, "skip", "Skip tour", style = FireButtonStyle.Quiet); Spacer(Modifier.weight(1f)); Pill(this@Tour, "next", if (step < 4) "Next" else "Finish", style = FireButtonStyle.Accent) } }, Modifier.fillMaxSize()) { ms, c ->
            val edge = 12.dp.roundToPx(); val low = c.maxHeight - (if (app.showsHints) FireSpec.BAR.roundToPx() else 0) - edge
            val p = ms.first().measure(androidx.compose.ui.unit.Constraints(maxWidth = c.maxWidth - 2 * edge, maxHeight = low - edge)); val w = p.width; val h = p.height
            layout(c.maxWidth, c.maxHeight) { val a = around; var x = (c.maxWidth - w) / 2; var y = (low - h) / 2
                if (a != null) { val midY = ((a.top + a.bottom) / 2 - h / 2f).toInt(); val midX = ((a.left + a.right) / 2 - w / 2f).toInt()
                    if (a.bottom > low) { x = midX; y = low - h } else if (c.maxWidth - a.right + m >= w + edge) { x = a.right.toInt(); y = midY } else if (a.left + m >= w + edge) { x = a.left.toInt() - w; y = midY }
                    else if (a.top >= h + 2 * edge) { x = midX; y = a.top.toInt() - h - edge / 2 } else { x = midX; y = a.bottom.toInt() + edge / 2 } }
                p.place(x.coerceIn(edge, maxOf(edge, c.maxWidth - w - edge)), y.coerceIn(edge, maxOf(edge, low - h))) } }
    }
}
