package app.hearth.roost.ui.roost

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.hearth.roost.firelight.FirePal
import app.hearth.roost.firelight.FireSetupSpec
import app.hearth.roost.firelight.fireFlame
import app.hearth.roost.firelight.fireSeg
import kotlin.math.abs
import kotlin.math.max

// moves to kit 38

/**
 * Roost's logo: a rooster, always with its comb, which is the family's flame. [eye] and [beak] from 0, closed, to 1, open; [comb] is the size of the flame,
 * [ASLEEP] to 1.
 */
data class RoostLook(val eye: Float, val comb: Float, val beak: Float) {
    companion object {
        const val COMB_ASLEEP = 0.74f; const val COMB_SETUP = 0.62f
        val Asleep = RoostLook(0f, COMB_ASLEEP, 0f); val Awake = RoostLook(1f, 1f, 1f)
        /** On the way from asleep to awake: eye, beak and comb together. */
        fun waking(e: Float) = RoostLook(e, COMB_ASLEEP + (1f - COMB_ASLEEP) * e, e)
        /** In the setup: the eye opens step by step and the comb grows, the beak opens only on the last. [flame] is what the kit's frame says, from [FireSetupSpec.FLAME_START] to 1. */
        fun setup(flame: Float): RoostLook { val q = ((flame - FireSetupSpec.FLAME_START) / (1f - FireSetupSpec.FLAME_START)).coerceIn(0f, 1f); return RoostLook(q, COMB_SETUP + (1f - COMB_SETUP) * q, ((q - 0.7f) / 0.3f).coerceIn(0f, 1f)) }
        private fun soft(t: Float, a: Float, b: Float): Float { val x = fireSeg(t, a, b); return x * x * (3f - 2f * x) }
        /** The splash at [t], 0 to 100: asleep, then it wakes, crows once and blinks. The three notes of [RoostSplashSound] follow the same times. */
        fun splash(t: Float): RoostLook { val blink = soft(t, 70f, 72f) * (1f - soft(t, 72.5f, 75f)); return RoostLook(soft(t, 38f, 52f) * (1f - blink), COMB_ASLEEP + (1f - COMB_ASLEEP) * soft(t, 46f, 54f), soft(t, 46f, 53f) * (1f - soft(t, 64f, 69f))) }
    }
}

private fun p(d: String) = PathParser().parsePathString(d).toPath()
private val head by lazy { p("M12.6 28.6C12.6 23.4 17 20.2 22.6 20.2C29.4 20.2 32.8 24.2 34 30C35.2 35.6 38.4 40.4 43 45H10C12.8 40.4 13.8 37 13.3 33.6C12.9 31.8 12.6 30.2 12.6 28.6Z") }
private val beakUp by lazy { p("M11.2 21.8L2.6 26.8L11 27.4Z") }
private val beakLow by lazy { p("M11 28.2L4.4 28.3L11.2 31.4Z") }

/** The logo on its grid of 48. Its eye is a real hole, as the flame's heart is. */
fun DrawScope.roostMark(pal: FirePal, look: RoostLook) = withTransform({ scale(size.minDimension / 48f, size.minDimension / 48f, pivot = Offset.Zero) }) {
    val k = -0.35f + 1.35f * look.eye; val lid = max(0.01f, abs(k) * 3.1f)
    // the eye: a round lower edge, and a lid that hangs below its middle asleep and above it awake
    val whole = Path().apply {
        fillType = PathFillType.EvenOdd; addPath(head)
        moveTo(17.4f, 27.2f); arcTo(Rect(17.4f, 24.1f, 23.6f, 30.3f), 180f, -180f, false)
        arcTo(Rect(17.4f, 27.2f - lid, 23.6f, 27.2f + lid), 0f, if (k > 0f) -180f else 180f, false); close()
    }
    drawPath(whole, pal.mark)
    val pupil = 1.25f * max(0f, (look.eye - 0.4f) / 0.6f); if (pupil > 0f) drawCircle(pal.mark, pupil, Offset(20.2f, 27f))
    withTransform({ rotate(18f * look.beak, Offset(11.2f, 24.8f)) }) { drawPath(beakUp, pal.markDim) }
    withTransform({ rotate(-20f * look.beak, Offset(11.2f, 29.6f)) }) { drawPath(beakLow, pal.markDim) }
    drawCircle(pal.markDim, 2.7f, Offset(9.4f, 37f))
    val f = 0.82f * look.comb
    withTransform({ translate(23f, 18.2f); scale(f, f, pivot = Offset.Zero); translate(-24.5f, -37f) }) { drawPath(fireFlame, pal.mark) }
}

@Composable
fun RoostMark(pal: FirePal, size: Dp, modifier: Modifier = Modifier, look: RoostLook = RoostLook.Asleep, label: String? = null) =
    Canvas(modifier.size(size).then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier)) { roostMark(pal, look) }

/** For FireSetupFrame(mark): it fills its box and moves on from step to step. */
@Composable
fun RoostSetupMark(pal: FirePal, flame: Float, animate: Boolean) {
    val at by animateFloatAsState(flame, if (animate) tween(FireSetupSpec.GROW_MS, easing = LinearEasing) else snap(), label = "roostSetup")
    Canvas(Modifier.fillMaxSize()) { roostMark(pal, RoostLook.setup(at)) }
}

object RoostSpec {
    /** The logo in the header of the lockscreen, on an empty page, and in a card of the settings. */
    val HEADER_MARK = 40.dp; val PAGE_MARK = 56.dp; val CARD_MARK = 28.dp
}
