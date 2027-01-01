package app.hearth.roost.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import app.hearth.roost.firelight.*

/** After the setup, by itself and once. */
fun App.tourWhenNew() { if (s.setupDone && !s.tourDone && !splash && screen !is SetupScreen && screen !is CrashScreen && overlays.isEmpty()) startTour() }
fun App.startTour() { goHome(); change { it.copy(tourDone = true) }; show(Tour(this)) }

/** Five short steps: how to unlock, and what is where in the settings. */
@Stable
class Tour(app: App) : Layer(app, "next") {
    var step by mutableIntStateOf(0); private set
    override val over = true
    private val names = listOf("How to unlock", "Your lockscreen", "Button combination", "Together with Hearth", "When something is wrong")
    private val keys get() = app.showsHints
    private fun text(i: Int) = when (i) {
        0 -> "Next time your device wakes, the rooster is there. " + if (app.controller) "Hold ${app.letter(Btn.A)} until the ring is full." + (if (app.plays) " Hold ${app.letter(Btn.X)} to go back to your last game." else "")
            else if (app.plays) "With a finger, hold “Hold to unlock” until the ring is full, or “Hold to play” for your last game." else "Hold the hint at the bottom right with a finger until the ring is full."
        // one line, so the card fits below on every screen
        1 -> "Turn it on or off, choose the clock, and try it."
        2 -> if (app.hasCombination) "Asks for your buttons before it unlocks." else "Off for now. It keeps casual users out."
        3 -> if (app.link.there) "Roost can take over Hearth’s look, its buttons and its volume." else "With Hearth on the device, Roost can take over its look, its buttons and its volume."
        else -> "System shows what Roost may do, and has a log you can copy. If Roost ever fails, it turns itself off and brings Android’s lockscreen back." }
    override fun exists(id: String) = id == "next" || id == "back" && step > 0 || id == "skip" && step < 4 && !keys
    override fun home() = "next"
    override val hints get() = listOfNotNull(Hint(Btn.A, if (step < 4) "Next" else "Finish"), if (step > 0) Hint(Btn.B, "Back") else null, if (step < 4) Hint(Btn.START, "Skip tour") else null)
    private fun end() { app.close(this); app.screen?.let { it.focus.at = it.home() } }
    override fun press(id: String) { when (id) { "back" -> { app.sounds.back(); step-- }; "skip" -> { app.sounds.back(); end() }; else -> if (step < 4) step++ else end() }; focus.at = "next" }
    override fun back(): Boolean { if (step > 0) { step--; focus.at = "next" } else end(); return true }
    override fun button(b: Btn): Boolean { if (b != Btn.START) return false; app.sounds.back(); end(); return true }

    /** The card this step speaks of. The first step speaks of the device itself: it has none. */
    internal fun items(density: Float): List<Pair<Rect, Float>> { val c = listOf(null, 0, 1, 2, 5)[step] ?: return emptyList(); return listOfNotNull(app.screen?.focus?.places?.get("card:$c")).map { it to FireSpec.TILE_RADIUS.value * density } }

    @Composable override fun Draw() { val pal = app.pal; val d = LocalDensity.current.density; val m = with(LocalDensity.current) { FireTourSpec.HOLE.toPx() }
        // the card may have to scroll into view first; the frame goes along
        LaunchedEffect(step) { listOf(null, 0, 1, 2, 5)[step]?.let { app.screen?.focus?.at = "card:$it" } }
        val stamp = (app.screen?.focus?.stamp ?: 0); val l = remember(step, stamp) { items(d) }
        val holes = l.map { (r, _) -> Rect(r.left - m, r.top - m, r.right + m, r.bottom + m) }
        FireTourVeil(pal, l.map { it.first }, holes, l.map { it.second })
        // clear of the camera and of the strip beside it
        val sides = fireCameraSides(); val dir = androidx.compose.ui.platform.LocalLayoutDirection.current; val camL = if (app.upright) 0.dp else sides.calculateLeftPadding(dir); val camR = if (app.upright) 0.dp else sides.calculateRightPadding(dir); val camT = if (app.upright) stripHeight() else 0.dp
        val around = if (holes.isEmpty()) null else Rect(holes.minOf { it.left }, holes.minOf { it.top }, holes.maxOf { it.right }, holes.maxOf { it.bottom })
        Layout({ FireTourCard(names[step], text(step), step, 5, pal, Modifier.widthIn(max = FireTourSpec.CARD_WIDTH).testTag("tour")) {
            if (step > 0) Pill(this@Tour, "back", "Back", style = FireButtonStyle.Quiet); if (exists("skip")) Pill(this@Tour, "skip", "Skip tour", style = FireButtonStyle.Quiet); Spacer(Modifier.weight(1f)); Pill(this@Tour, "next", if (step < 4) "Next" else "Finish", style = FireButtonStyle.Accent) } }, Modifier.fillMaxSize()) { ms, c ->
            // beside the item, else above it, else below it. Only where 400 fits nowhere it stands beside it a little narrower: it never covers what it speaks of
            val edge = 12.dp.roundToPx(); val l0 = camL.roundToPx() + edge; val r0 = c.maxWidth - camR.roundToPx() - edge; val top = camT.roundToPx(); val near = 6.dp.roundToPx(); val low = c.maxHeight - (if (app.showsHints) FireSpec.BAR.roundToPx() else 0) - edge
            val a = around; val card = ms.first(); val full = minOf(FireTourSpec.CARD_WIDTH.roundToPx(), r0 - l0); val high = if (a == null) 0 else card.maxIntrinsicHeight(full)
            val right = a != null && r0 - a.right + m >= full; val left = a != null && a.left + m - l0 >= full
            val above = a != null && a.top - high >= near + top; val below = a != null && a.bottom + high <= low + 8.dp.roundToPx() // up to 8 into the air round the item, which is 12
            val room = if (a == null) 0 else maxOf(a.left - l0, r0 - a.right).toInt()
            val slim = a != null && !right && !left && !above && !below && room >= (if (exists("skip")) 340.dp else 200.dp).roundToPx() && card.maxIntrinsicHeight(minOf(full, room)) <= low - edge - top
            val p = card.measure(androidx.compose.ui.unit.Constraints(maxWidth = if (slim) minOf(full, room) else full, maxHeight = low - near - top)); val w = p.width; val h = p.height
            layout(c.maxWidth, c.maxHeight) { var x = (c.maxWidth - w) / 2; var y = (low - h) / 2
                if (a != null) { val midY = ((a.top + a.bottom) / 2 - h / 2f).toInt().coerceIn(top + edge, maxOf(top + edge, low - h)); x = ((a.left + a.right) / 2 - w / 2f).toInt(); val over = a.top.toInt() - h
                    if (right || slim && r0 - a.right >= a.left - l0) { x = a.right.toInt(); y = midY } else if (left || slim) { x = a.left.toInt() - w; y = midY }
                    else if (above) y = maxOf(minOf(top + edge, over), over - near) else y = minOf(a.bottom.toInt() + near, low - h) }
                p.place(x.coerceIn(l0, maxOf(l0, r0 - w)), y.coerceAtLeast(top + near)) } }
    }
}
