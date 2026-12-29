package app.hearth.roost.ui.roost

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import app.hearth.roost.firelight.*

// moves to kit 38

object RoostHoldSpec { val RING = 52.dp; val THICK = 3.dp }

/**
 * A hint whose button is held: a ring in the accent goes round the key as far as it was held, [share] from 0 to 1. It fills in 0.9 s and empties in 0.3 s; the app
 * moves it. A finger on the hint holds it too ([onHold], then [onLet]).
 */
@Composable
fun RoostHoldHint(hint: FireHint, share: () -> Float, pal: FirePal, onHold: (Long) -> Unit, onLet: () -> Unit) = Box(
    Modifier
        .pointerInput(Unit) { awaitEachGesture { val d = awaitFirstDown(); d.consume(); onHold(d.uptimeMillis); waitForUpOrCancellation(); onLet() } }
        .drawWithContent {
            drawContent(); val s = share(); if (s <= 0f) return@drawWithContent
            val key = FireSpec.HINT_KEY.toPx(); val w = RoostHoldSpec.THICK.toPx(); val d = RoostHoldSpec.RING.toPx() - w; val at = (key - d) / 2f
            drawArc(pal.accent, -90f, 360f * s, false, Offset(at, size.height / 2f - d / 2f), Size(d, d), style = Stroke(w, cap = if (s < 1f) StrokeCap.Round else StrokeCap.Butt))
        },
) { FireHintItem(hint, pal) }
