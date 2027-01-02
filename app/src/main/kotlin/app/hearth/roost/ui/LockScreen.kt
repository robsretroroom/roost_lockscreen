package app.hearth.roost.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.hearth.roost.LockModel
import app.hearth.roost.LockModel.Phase
import app.hearth.roost.Words
import app.hearth.roost.firelight.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/** A hold as the eye sees it: quick at first, then slower. */
private fun ease(p: Float) = 1f - (1f - p) * (1f - p)

/** The lockscreen. [still] stands for a picture in a test: how far the card has glided. [mirror]: only the picture, while another one keeps the time. */
@Composable
fun LockScreen(app: App, m: LockModel, uptime: () -> Long, still: Float? = null, mirror: Boolean = false) = Units(app) {
    val pal = app.pal; val a = app.animate
    // nothing moves by itself: frames are only asked for while something is held, falls back or starts
    val runs = m.moving || m.phase == Phase.STARTING || m.phase == Phase.DONE
    if (still == null && !mirror) LaunchedEffect(runs) { if (!runs) return@LaunchedEffect; var last = -1L; while (isActive) withFrameNanos { t -> if (last >= 0) m.step(((t - last) / 1_000_000).coerceIn(0, 1000)); last = t } }
    if (still == null && !mirror) LaunchedEffect(m) { while (isActive) { delay(1000); m.second() } }
    // without animations the ring still fills, because it shows how long to hold; everything else changes at once, when it is full
    val awake = m.phase == Phase.DONE || m.phase == Phase.STARTING
    val e = if (awake) 1f else if (m.phase == Phase.COMBINATION) 0.5f else if (a) ease(m.share) else 0f
    val warm = { if (m.which == Btn.A && m.phase != Phase.COMBINATION) e else 0f }; val art = { if (m.which == Btn.X && m.phase != Phase.COMBINATION) e else 0f }
    val glide = remember(m) { Animatable(still ?: 0f) }
    val starting = m.phase == Phase.STARTING || m.started || still != null
    LaunchedEffect(starting) { if (still != null) return@LaunchedEffect; val to = if (starting) 1f else 0f; if (a) glide.animateTo(to, tween(FireGameCardSpec.GLIDE_MS, easing = FastOutSlowInEasing)) else glide.snapTo(to); if (starting && mirror) m.arrives() }
    val go = glide.value; val rest = (1f - go * 1.6f).coerceIn(0f, 1f)
    val now = LocalNow.current ?: produceState(app.device.now()) { while (true) { value = app.device.now(); delay(1000 - value % 1000 + 20) } }.value
    val battery = LocalClock.current?.second ?: produceState(app.device.battery()) { while (true) { delay(20_000); value = app.device.battery() } }.value
    // on 4:3 and square the clock and the whole card of the combination don't fit below each other: while it asks, the clock makes room, and the header says the exact time
    val room = app.narrow && !app.upright && m.phase == Phase.COMBINATION
    val (h, min) = Words.of(now); val h24 = app.device.h24(); val words = app.s.words

    // the card has arrived: from here on exactly the picture Cauldron and Skewer go on with
    val g0 = m.game; if (starting && go == 1f && g0 != null) { FireStartingCard(g0.title, g0.cover, m.glow, pal, animate = a); return@Units }

    // the veil over the picture is Hearth's: the words read on any picture
    val own = app.artwork.behind(m) ?: app.picture
    FireBackdrop(pal, art = if (own == null) null else ({
        // a game without any artwork starts on the plain warm room, as in Cauldron and Skewer
        Box(Modifier.fillMaxSize().alpha(if (m.glow == null) 1f - go else 1f)) { Image(own.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop); FireVeil(pal) } })) {
        FireHoldLight(pal, warm, art, m.glow)
        var all by remember { mutableStateOf(IntSize.Zero) }; var card by remember { mutableStateOf(Rect.Zero) }
        // only clear of the camera: Android's bars come and go while another app is on its way to the front, and nothing here may jump with them
        // whatever becomes of the hint under a finger, for the bar changes while it is held: when no finger is down any more, nothing is held
        Column(Modifier.fillMaxSize().pointerInput(m) { awaitPointerEventScope { while (true) { if (awaitPointerEvent(PointerEventPass.Final).changes.none { it.pressed }) m.release(FINGER) } } }.onSizeChanged { all = it }.then(if (app.upright) Modifier.windowInsetsPadding(WindowInsets.displayCutout) else Modifier.fireClearOfCamera())) {
            FireHeader(Modifier.alpha(rest), side = app.side, right = {
                // in numbers the clock itself says the exact time
                if (words || room) FireStatus(Words.clock(now, h24), battery, pal) else if (battery != null) Txt("$battery%", FireType.BODY, pal.sub)
            }) { FireRoosterMark(FireRooster.waking(e), pal, 40.dp, label = "Roost"); Spacer(Modifier.weight(1f)) }
            val clock = @Composable { FireClock(Words.day(now), if (words) Words.time(h, min) else listOf(Words.numbers(h, min, h24)), words, pal, Modifier.alpha(rest).testTag("clock"), app.narrow) }
            val beside = @Composable { if (m.phase == Phase.COMBINATION) Ask(app, m) else m.card?.let { g ->
                FireGameCard(g.title, Words.played(g.lastPlayed, now, h24), g.cover, go > 0.5f, pal, Modifier.testTag("card").onGloballyPositioned { val r = placeOf(it); if (go == 0f || still != null) card = r }.graphicsLayer {
                    // into the middle of the whole screen, without a new layout
                    translationX = (all.width / 2f - card.center.x) * go; translationY = (all.height / 2f - card.center.y) * go
                    val s = 1f + (FireGameCardSpec.STARTING_SCALE - 1f) * go; scaleX = s; scaleY = s }, a, stillRunning = m.stillRunning) } }
            if (app.narrow) Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = app.side).padding(bottom = FireSpec.EDGE), Arrangement.spacedBy(FireSpec.GAP, Alignment.Bottom)) { if (!room) clock(); beside() }
            else Row(Modifier.weight(1f).fillMaxWidth().padding(horizontal = app.side).padding(bottom = FireSpec.EDGE), Arrangement.SpaceBetween, Alignment.Bottom) { clock(); beside() }
            Bar(app, m, Modifier.alpha(rest), uptime)
        }
        m.note?.takeIf { m.phase == Phase.REST }?.let {
            // in the free half of the bar, so it covers neither the time nor the game; on a narrow screen that is full, and it stands under the header
            Box(Modifier.fillMaxSize().then(if (app.upright) Modifier.windowInsetsPadding(WindowInsets.displayCutout) else Modifier.fireClearOfCamera()).padding(horizontal = app.side).padding(top = FireSpec.HEADER, bottom = (FireSpec.BAR - FireMessageSpec.HEIGHT) / 2), if (app.narrow) Alignment.TopCenter else Alignment.BottomStart) { FireMessage(it, pal, ok = false) }
        }
    }
}

private const val UNLOCK = "Hold to unlock"; private const val PLAY = "Hold to play"; private const val OVER = "Hold to start over"; private const val BACK = "Hold to go back"
private val HELD = mapOf(UNLOCK to Btn.A, PLAY to Btn.X, OVER to Btn.B, BACK to Btn.B)
/** All fingers are one: it holds one hint at a time. */
private const val FINGER = "finger"
/** What is held here, in the order of every bar. */
@Composable
private fun Bar(app: App, m: LockModel, mod: Modifier, uptime: () -> Long) {
    // while the bar changes it can still ask for a hint it had a moment ago, so each word says by itself whose it is
    val l = when (m.phase) { Phase.COMBINATION -> listOf(Btn.B to if (m.entered == 0) BACK else OVER); else -> listOfNotNull(Btn.A to UNLOCK, if (m.canPlay) Btn.X to PLAY else null) }
    val hints = l.map { (b, w) -> FireHint(app.letter(b), w, priority = 0, onHold = { m.press(FINGER, b, uptime()) }, onLet = { m.release(FINGER) }) }
    FireBottomBar(app.pal, hints, mod, side = app.side, item = { h -> val b = HELD[h.label] ?: return@FireBottomBar
        key(b) { FireHoldHint(h, { if (m.which == b) m.share else 0f }, app.pal) } })
}

/** The button combination, in the place of the game's card. It never shows which button was pressed. */
@Composable
private fun Ask(app: App, m: LockModel) { val pal = app.pal
    Column(Modifier.width(FireGameCardSpec.WIDTH).card(app, FireSpec.CARD_RADIUS).padding(FireSpec.GAP).testTag("card"), Arrangement.spacedBy(FireSpec.EDGE)) {
        Title("Your combination")
        FirePressEmbers(m.entered, m.length, pal, Modifier.padding(vertical = FireSpec.EDGE))
        Txt(m.note ?: "Each press lights an ember", FireType.SMALL, if (m.note != null) pal.text else pal.sub)
        if (m.forgotten) Column(verticalArrangement = Arrangement.spacedBy(FireSpec.EDGE / 3)) {
            Txt("Forgot your combination?", FireType.BODY, weight = FontWeight.SemiBold)
            Txt("Leave the screen on. Roost opens in ${Words.left(m.left)} and removes it.", FireType.SMALL, pal.sub, lines = 2)
        }
    }
}
