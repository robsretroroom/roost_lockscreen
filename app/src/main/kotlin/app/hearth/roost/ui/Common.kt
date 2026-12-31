package app.hearth.roost.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import app.hearth.roost.Words
import app.hearth.roost.firelight.*

/** The size of the screen in the app's own units, clear of the camera. */
val LocalSize = compositionLocalOf { DpSize(830.dp, 467.dp) }
/** What a picture test shows instead of the time and the battery. */
val LocalClock = compositionLocalOf<Pair<String, Int?>?> { null }

val App.side: Dp get() = if (narrow) 16.dp else 28.dp

@Composable
fun Txt(text: String, size: TextUnit = FireType.BODY, color: Color = LocalApp.current.pal.text, modifier: Modifier = Modifier, weight: FontWeight = FontWeight.Medium, lines: Int = 1) =
    BasicText(text, modifier, style = fireText(size, color, weight), maxLines = lines, overflow = TextOverflow.Ellipsis)
@Composable
fun Title(text: String, size: TextUnit = FireType.CARD_TITLE, color: Color = LocalApp.current.pal.text, modifier: Modifier = Modifier, lines: Int = 1) =
    BasicText(text, modifier, style = fireTitle(size, color), maxLines = lines, overflow = TextOverflow.Ellipsis)
@Composable
fun Caps(text: String, color: Color = LocalApp.current.pal.sub, modifier: Modifier = Modifier) = BasicText(text.uppercase(), modifier, style = fireCaps(color), maxLines = 1, overflow = TextOverflow.Ellipsis)

@Composable
fun Clock() {
    val app = LocalApp.current; if (app.upright) return // the strip beside the camera has it
    val c = LocalClock.current ?: now()
    FireStatus(c.first, c.second, app.pal)
}
/** The strip beside the camera, held upright, with the time and the battery. Pages stand under it, windows keep clear of it by [stripHeight]. */
@Composable
fun Strip() { val app = LocalApp.current; if (app.upright) { val c = LocalClock.current ?: now(); FireCameraStrip(c.first, c.second, app.pal, height = stripHeight()) } }
/** As high as the camera's cutout and Android's status bar, at least 24: the kit's own measure. */
@Composable
fun stripHeight(): Dp { val d = LocalDensity.current; val room = WindowInsets.displayCutout.union(WindowInsets.statusBars).getTop(d); return maxOf(24.dp, with(d) { room.toDp() }) }
/** The bar with the hints of [layer]. */
@Composable
fun HintBar(layer: Layer, hints: List<FireHint>) = FireBottomBar(layer.app.pal, hints, side = layer.app.side)

@Composable
private fun now(): Pair<String, Int?> {
    val app = LocalApp.current
    val s = produceState(Words.clock(app.device.now(), app.device.h24()) to app.device.battery()) {
        while (true) { value = Words.clock(app.device.now(), app.device.h24()) to app.device.battery(); kotlinx.coroutines.delay(10_000) }
    }
    return s.value
}

/** The hints of [layer] for the kit's bar: with the letters printed on this controller, and as buttons for a finger. */
@Composable
fun hintsOf(layer: Layer): List<FireHint> {
    val app = layer.app
    if (!app.showsHints) return emptyList()
    // under a window only the window's hints show
    if (app.top !== layer) return emptyList()
    // the order of every bar goes by the button's role, not by the letter printed on it
    val roles = java.util.IdentityHashMap<FireHint, String>()
    return fireInOrder(layer.hints.map { h -> FireHint(app.letter(h.btn) + (h.with?.let { "/" + app.letter(it) } ?: ""), h.word, priority = firePriority(h.with?.let { h.btn.name + "/" + it.name } ?: role(h.btn)), onFirst = h.with?.let { { app.press(h.btn); app.touched = true } }, onClick = { app.press(h.with ?: h.btn); app.touched = true }).also { roles[it] = role(h.btn) } }) { roles[it]!! }
}
private fun role(b: Btn) = when (b) { Btn.START -> "Start"; Btn.SELECT -> "Select"; else -> b.name }

@Composable
fun Pill(layer: Layer, id: String, label: String, modifier: Modifier = Modifier, style: FireButtonStyle = FireButtonStyle.Glass, icon: List<String>? = null) =
    FireButton(label, layer.app.pal, layer.lit(id), modifier.item(layer, id, label), style, icon, layer.app.animate)
fun Modifier.card(app: App, radius: Dp = FireSpec.TILE_RADIUS) = this.fireGlass(app.pal, RoundedCornerShape(radius))

/** Something to choose in a dialog or a menu. */
@Composable
fun MenuRow(layer: Layer, id: String, label: String, icon: List<String>? = null, sub: String? = null, modifier: Modifier = Modifier, trailing: (@Composable RowScope.() -> Unit)? = null) =
    FireRow(label, layer.app.pal, layer.lit(id), modifier.item(layer, id, label), sub, icon, animate = layer.app.animate, trailing = trailing)

/** The time, for the big clock. The picture tests give a fixed one. */
val LocalNow = compositionLocalOf<Long?> { null }

/** The bar of the sound volume: it fills with the accent, and a finger can pull its knob. */
@Composable
fun Position(app: App, pal: FirePal, share: Float, m: Modifier, lit: Boolean = false, seek: (Float) -> Unit) {
    var drag by remember { mutableStateOf<Float?>(null) }
    BoxWithConstraints(m.height(28.dp).pointerInput(Unit) { detectTapGestures { app.touch { seek((it.x / size.width).coerceIn(0f, 1f)) } } }
        .pointerInput(Unit) { detectHorizontalDragGestures(onDragEnd = { drag?.let(seek); drag = null }, onDragCancel = { drag = null }) { c, _ -> drag = (c.position.x / size.width).coerceIn(0f, 1f) } }, contentAlignment = Alignment.CenterStart) {
        val x = (drag ?: share).coerceIn(0f, 1f); FireBarTrack(x, pal, pal.text.copy(alpha = 0.28f), height = 5.dp)
        val knob = if (lit) 26.dp else 18.dp // it grows round its middle
        Box(Modifier.offset(x = (maxWidth - 18.dp) * x + 9.dp - knob / 2).size(knob).fireFocus(lit, FireFocusKind.Grow, knob / 2, pal, false).background(if (lit) pal.focusFill else pal.text, CircleShape).border(2.dp, pal.accent, CircleShape))
    }
}
