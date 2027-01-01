package app.hearth.roost.ui

import android.content.res.Configuration
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import app.hearth.roost.R
import app.hearth.roost.firelight.*

/** The same numbers as Hearth's ScaleSpec: one unit is a fixed share of the screen's short side, so everything looks equally big in every app. */
object Scale { const val SHORT = 420f; const val FACTOR = 0.9f; const val MIN = 0.9f; const val MAX = 1.7f; const val NARROW = 640f; const val UPRIGHT = 1.1f }

/** How many pixels one unit has on a screen of [w] by [h] pixels. */
fun unit(w: Float, h: Float, density: Float) = density * (minOf(w, h) / density / Scale.SHORT).coerceIn(Scale.MIN, Scale.MAX) * Scale.FACTOR

val Serif = FontFamily(Font(R.font.fraunces_medium, FontWeight.Medium), Font(R.font.fraunces_semibold, FontWeight.SemiBold))

/** What scrolls to the item with the focus leaves the same room around it as the kit's lists. */
@OptIn(ExperimentalFoundationApi::class)
private class Air(private val air: Float) : BringIntoViewSpec { override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float) = fireAirScroll(offset, size, containerSize, air) }

/** The kit's units for whatever is drawn inside: every screen of Roost, the lockscreen too, is measured in them. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Units(app: App, content: @Composable () -> Unit) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val base = LocalDensity.current; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat()
    val per = unit(w, h, base.density)
    val uw = w / per; val uh = h / per
    app.narrow = uw < Scale.NARROW; app.upright = uh > uw * Scale.UPRIGHT; app.licencesNarrow = uw < FIRE_LICENCES_WIDE.value
    val conf = LocalConfiguration.current; val scaled = remember(conf, uw, uh) { Configuration(conf).apply { screenWidthDp = uw.toInt(); screenHeightDp = uh.toInt() } }
    app.systemDark = conf.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    CompositionLocalProvider(LocalDensity provides Density(per, 1f), LocalConfiguration provides scaled, LocalFireBand provides false, LocalFireSerif provides Serif, LocalApp provides app, LocalSize provides DpSize(uw.dp, uh.dp), LocalBringIntoViewSpec provides remember(per) { Air(FireSpec.LIST_AIR.value * per) }) {
        content()
    }
}

/** Everything on the screen: the page, what lies over it, the message at the bottom, and the splash. */
@Composable
fun Root(app: App, splashAt: Float? = null) = Units(app) {
        val pal = app.pal
        FireBackdrop(pal) {
            val s = app.screen
            if (app.animate) Crossfade(s, animationSpec = tween(160), label = "screen") { it?.Draw() } else key(s) { s?.Draw() }
            // the newest thing over the page; those under it wait
            val t = app.overlays.lastOrNull()
            if (t != null) key(t) { Over(app, t) }
            app.note?.let { n -> Box(Modifier.fillMaxSize().then(if (app.setupRow) Modifier.windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime).only(WindowInsetsSides.Bottom)) else Modifier).then(if (app.upright) Modifier else Modifier.fireClearOfCamera()).padding(horizontal = 16.dp).padding(bottom = FireSpec.EDGE + if (app.setupRow) FireWideSpec.BUTTON + FireWideSpec.EDGE else if (app.showsHints) FireSpec.BAR else 0.dp), contentAlignment = Alignment.BottomCenter) { FireMessage(n.text, pal, ok = n.ok) } }
            if (app.splash || splashAt != null) Splash(app, splashAt)
        }
        // a new version that was found behind a window, the setup or the tour is told as soon as that is over
        LaunchedEffect(app.free, app.updates.untold) { app.updates.tell() }
        // whatever a screen does: the focus never stands on something that isn't drawn
        val top = app.top; val at = top?.focus?.at
        LaunchedEffect(top, at, app.narrow, app.upright) { if (top != null) { repeat(4) { withFrameNanos { } }; top.rescue() } }
}

/** A window or a menu over the page: the page behind is dimmed, and the bar shows the window's own hints. */
@Composable
private fun Over(app: App, t: Layer) {
    if (t is Tour) { t.Draw(); if (app.showsHints) Bar(app, t); return }
    val pal = app.pal
    val close = Modifier.focusProperties { canFocus = false }.clickable(remember { MutableInteractionSource() }, indication = null) { app.touch { app.sounds.back(); t.back() } }
    // the panels stand beside the dimmed layer, never inside it: Compose would crash
    FireScrim(pal, close)
    Box(Modifier.fillMaxSize().padding(bottom = if (app.setupRow) FireWideSpec.TOP + FireWideSpec.BUTTON + FireWideSpec.EDGE else if (app.windowHints) FireSpec.BAR else 0.dp).then(if (app.upright) Modifier.padding(top = stripHeight()) else Modifier.fireClearOfCamera())) { t.Draw() }
    if (app.windowHints) Bar(app, t)
}
@Composable
private fun Bar(app: App, t: Layer) = Column(Modifier.fillMaxSize().then(if (app.upright) Modifier else Modifier.fireClearOfCamera())) { Spacer(Modifier.weight(1f)); if (t is CombinationWindow) t.Bar(hintsOf(t)) else HintBar(t, hintsOf(t)) }

/** The splash after the setup: the rooster sleeps, the warm light rises, and it wakes and crows. The clock runs from 0 to 100. */
@Composable
private fun Splash(app: App, still: Float?) {
    var t by remember { mutableFloatStateOf(still ?: 0f) }
    if (still == null) LaunchedEffect(Unit) { animate(0f, 100f, animationSpec = tween(FireSplashSpec.TOTAL_MS, easing = LinearEasing)) { v, _ -> t = v }; app.endSplash() }
    Box(Modifier.fillMaxSize().focusProperties { canFocus = false }.clickable(remember { MutableInteractionSource() }, indication = null) { app.endSplash() }) {
        // the logo comes in from nothing; the frame fades it out again
        FireSplashFrame("Roost", app.pal, still ?: t) { FireRoosterMark(FireRooster.splash(still ?: t), app.pal, FireSplashSpec.LOGO, Modifier.alpha(fireSeg(still ?: t, 2f, 14f))) }
    }
}
