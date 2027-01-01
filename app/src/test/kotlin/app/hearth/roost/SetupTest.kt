package app.hearth.roost

import app.hearth.roost.guard.Place
import app.hearth.roost.ui.*
import androidx.compose.ui.test.SemanticsMatcher
import com.github.takahirom.roborazzi.captureRoboImage
import androidx.compose.ui.test.onRoot
import org.junit.Assert.*
import org.junit.Test
import org.robolectric.annotation.Config

/** The way through the setup: Android's own lockscreen only goes when Roost was seen to open. */
class SetupTest : Shots() {
    private val setup get() = app.screen as SetupScreen
    private fun fresh(s: (Settings) -> Settings = { it }) = open({ s(it.copy(setupDone = false, tourDone = false, confirmLetter = "")) })
    @Test fun theWholeWay() { keeper.root = false; device.over = false; device.notes = false; fresh(); assertEquals("next", at.let { if (it == "confirm") { on { a -> a.change { s -> s.copy(confirmLetter = "A") } }; app.top!!.focus.at = "next"; "next" } else it }); press(Btn.A); assertEquals(SetupScreen.Step.ACCESS, setup.step)
        assertEquals("root", at); press(Btn.A); assertNotEquals("nothing yet", true, app.grants.root); keeper.root = true; press(Btn.A); assertEquals("over", at); press(Btn.A); assertEquals(listOf("over"), device.asked); device.over = true; on { it.back() }; assertEquals("note", at); device.notes = true; on { it.back() }; assertEquals("next", at); assertFalse(app.guard.on); press(Btn.A)
        assertEquals(SetupScreen.Step.LOCK, setup.step); on { setup.focus.at = "next" }; press(Btn.A); assertEquals(SetupScreen.Step.READY, setup.step); assertEquals("try", at); assertFalse("Done can't be chosen yet", setup.exists("done")); assertFalse(app.guard.on)
        keeper.opens = false; press(Btn.A); assertEquals(1, keeper.tried); assertFalse("left in another way: nothing worked", setup.worked); assertFalse(app.guard.on); keeper.opens = true; press(Btn.A); assertTrue(setup.worked); assertTrue("only now", app.guard.on); assertEquals("done", at); assertFalse(setup.exists("skip"))
        press(Btn.A); assertEquals("the splash", 1, sounds.splashed); assertTrue(app.s.setupDone); on { it.endSplash() }; assertTrue("then the tour", app.top is Tour); repeat(4) { press(Btn.A) }; assertTrue(app.top is Tour); press(Btn.A); assertTrue(app.top is SettingsHome); assertTrue(app.s.tourDone) }
    @Test fun skipLeavesEverything() { fresh(); on { repeat(3) { _ -> setup.press("next") } }; assertTrue(setup.exists("skip")); on { setup.press("skip") }; assertTrue(app.s.setupDone); assertFalse(app.guard.on); assertEquals("no splash", 0, sounds.splashed); assertTrue(app.top is Tour) }
    @Test fun withAPin() { device.pin = true; fresh(); on { it.askRoot(true); setup.press("next") }; assertTrue(setup.exists("pin")); on { setup.press("pin") }; assertTrue(app.top is Question); press(Btn.A); assertEquals(1, device.security); on { setup.press("next"); setup.press("next") }; assertFalse("nothing to try", setup.exists("try")); assertEquals("the one thing still open", "pin", at); assertTrue(setup.exists("skip")) }
    @Test fun aCombinationInTheSetup() { fresh(); on { setup.press("next"); setup.press("next"); setup.press("combination") }; assertTrue(app.top is CombinationWindow); val l = List(4) { Place.UP }; on { a -> repeat(2) { l.forEach { p -> a.tap(p) }; a.entering!!(null) } }; assertTrue(app.hasCombination); assertTrue(app.top is SetupScreen) }
    @Test fun againFromTheSettings() { open(); on { it.open(SetupScreen(it)) }; press(Btn.B); assertTrue(app.top is SettingsHome); on { it.open(SetupScreen(it)); repeat(3) { _ -> setup.press("next") }; setup.press("try"); setup.press("done") }; assertEquals("the splash plays each time the setup is finished", 1, sounds.splashed); on { it.endSplash() }; assertTrue("the tour doesn't start again by itself", app.top is SettingsHome) }
    @Test fun noSplashWhenLeftEarlyOrWithoutAnimations() { open(); on { it.open(SetupScreen(it)); repeat(3) { _ -> setup.press("next") }; setup.press("skip") }; assertEquals("left early", 0, sounds.splashed); on { it.change { s -> s.copy(animations = false) }; it.open(SetupScreen(it)); repeat(3) { _ -> setup.press("next") }; setup.press("try"); setup.press("done") }; assertEquals("without animations", 0, sounds.splashed); assertTrue(app.top is SettingsHome) }
    private fun says(t: String) = rule.onAllNodes(androidx.compose.ui.test.hasText(t), useUnmergedTree = true).fetchSemanticsNodes().count { it.layoutInfo.isPlaced }
    /** "Confirm button" before and after it was learned, as a card and as a row below Hearth's; the window that waits, here and in the settings; and the letter. */
    private fun confirm(hearthThere: Boolean) { device.hearth = hearthThere; make { it.copy(setupDone = false, tourDone = false, confirmLetter = "", controller = 1) }; if (hearthThere) app.link.take(hearth.copy(confirm = "")); app.start(); show { Root(app) }; val before = "Press here, then press the button you use to confirm"
        assertTrue(setup.exists("confirm")); assertEquals(1, says("Confirm button")); assertEquals(1, says(before))
        for ((swapped, letter) in listOf(false to "A", true to "A", true to "B")) { on { setup.press("confirm") }; assertTrue(app.top is LearnWindow); assertEquals(1, says("Press the button you use to confirm")); assertEquals(1, says("Then choose the letter on it.")); assertEquals(1, says("Cancel")); on { it.learning!!(swapped) }
            assertEquals(1, says("Which letter is on that button?")); val now = if (swapped) "B" else "A"; assertEquals("the current letter has the focus", if (swapped) "c:1" else "c:0", at); assertEquals(now, app.letters.confirm); on { it.top!!.press(if (letter == "A") "c:0" else "c:1") }; assertTrue(app.top is SetupScreen); assertEquals("next", at); assertEquals(1, says("$letter confirms. Press to change")); assertEquals(0, says(before)) }
        on { setup.press("confirm"); it.top!!.back() }; assertTrue(app.top is SetupScreen); assertEquals("cancelled: as before", 1, says("B confirms. Press to change")); assertNull(app.learning)
        on { it.change { s -> s.copy(setupDone = true) }; it.goHome(); it.open(SettingsPage(it, 4)); it.show(LearnWindow(it)) }; assertEquals("the same in the settings", 1, says("Then choose the letter on it.")) }
    @Test fun theConfirmButtonAsACard() = confirm(false)
    @Test fun theConfirmButtonAsARow() = confirm(true)
    @Test @Config(qualifiers = PHONE) fun theConfirmButtonOnAPhone() = confirm(true)
    @Test fun almostReady() { keeper.root = false; device.over = false; fresh(); on { repeat(3) { _ -> setup.press("next") } }; assertEquals(1, says("Almost ready")); assertEquals("what is missing, in rows", listOf("root", "over"), listOf("root", "over", "pin", "try").filter { setup.exists(it) }); assertEquals("root", at); assertTrue("both show", setup.focus.places.keys.containsAll(listOf("root", "over"))); keeper.root = true; press(Btn.A); assertEquals("a single one is left", "over", at); assertFalse(setup.exists("root"))
        press(Btn.A); assertEquals(listOf("over"), device.asked); keeper.root = true; device.over = true; on { it.askRoot(true); it.back() }; assertEquals(0, says("Almost ready")); assertEquals(1, says("See if it opens")) }
    /** On 4:3 the first press brings the hints: Next stays where it is and keeps the focus. */
    @Test @Config(qualifiers = SQUARE) fun nextStaysInPlace() { make { it.copy(setupDone = false, tourDone = false, confirmLetter = "A", controller = 2) }; app.start(); show { Root(app) }; on { setup.press("next"); setup.focus.at = "next" }; assertFalse(app.controller); val before = setup.focus.places["next"]!!; val back = setup.focus.places["back"]!!; on { it.change { s -> s.copy(controller = 1) } }; settle(400); assertTrue(app.controller); assertEquals("next", at); assertEquals(before, setup.focus.places["next"]!!); assertEquals(back, setup.focus.places["back"]!!) }
    /** The large row: no hints, Next at the right in every step, also alone, and the key that goes back only with a controller. */
    private fun row(upright: Boolean) { make { it.copy(setupDone = false, tourDone = false, confirmLetter = "B", confirmIsB = true, controller = 2) }; app.start(); show { Root(app) }; on { it.askRoot(true) }; val w = rule.onRoot().fetchSemanticsNode().size.width; var right = -1f
        for (step in SetupScreen.Step.entries) { assertTrue(setup.hints.isEmpty()); val p = setup.focus.places; val on = listOf("next", "skip", "done").first { setup.exists(it) }; val r = p[on]!!; assertEquals("$step: 56 high", 56 * u, r.height, 2f); if (right >= 0) assertEquals("$step: at the right, in the same place", right, r.right, 2f); right = r.right
            p["back"]?.let { b -> assertTrue("$step: Back stands before it", b.right < r.left); assertEquals("$step: equally wide", b.width, r.width, 2f) }; if (upright) { assertEquals(16f, (w - r.right) / u, 1f); if (step == SetupScreen.Step.WELCOME) assertEquals("alone it takes the row", 16f, r.left / u, 1f) } else assertTrue("$step: ${r.width / u}", r.width <= 321 * u)
            fun key() = rule.onAllNodes(androidx.compose.ui.test.hasText("A"), useUnmergedTree = true).fetchSemanticsNodes().size
            assertEquals("$step: no key by touch", 0, key()); on { it.change { s -> s.copy(controller = 1) } }; assertEquals("$step: the printed letter that goes back", if (step == SetupScreen.Step.WELCOME) 0 else 1, key()); on { it.change { s -> s.copy(controller = 2) } }; if (step != SetupScreen.Step.READY) on { setup.press("next") } } }
    @Test fun theLargeRow() = row(false)
    @Test @Config(qualifiers = SQUARE) fun theLargeRowOnASquareScreen() = row(false)
    @Test @Config(qualifiers = PHONE) fun theLargeRowOnAPhone() = row(true)
    /** "Skip" is glass, "Next" has the accent: what the picture shows in the middle of the button's upper part, without the focus. */
    @Test fun skipIsAlwaysGlass() { keeper.root = true; device.over = true; device.notes = false; fresh(); on { it.askRoot(true); setup.press("next"); setup.focus.at = "back" }; settle(600)
        fun accent(): Boolean { val r = setup.focus.places["next"]!!; rule.onRoot().captureRoboImage("build/skip.png"); val p = androidx.compose.ui.graphics.Color(android.graphics.BitmapFactory.decodeFile("build/skip.png").getPixel((r.left + r.width / 2).toInt(), (r.top + 6 * u).toInt())); return kotlin.math.abs(p.red - app.pal.accent.red) + kotlin.math.abs(p.green - app.pal.accent.green) + kotlin.math.abs(p.blue - app.pal.accent.blue) < 0.1f }
        fun word(w: String) = rule.onAllNodes(androidx.compose.ui.test.hasText(w), useUnmergedTree = true).fetchSemanticsNodes().size
        assertTrue(app.grants.ready); assertEquals("only the notifications are missing", 1, word("Skip")); assertFalse("Skip is glass", accent()); device.notes = true; on { it.back(); setup.focus.at = "back" }; settle(600); assertEquals(1, word("Next")); assertTrue("Next has the accent", accent()) }
    /** A window inside the setup has no hints and stays above the setup's buttons. Only the combination keeps its bar, and then the buttons make room. */
    private fun windowsInside() { make { it.copy(setupDone = false, tourDone = false, confirmLetter = "A", controller = 1) }; app.start(); show { Root(app) }; on { it.askRoot(true); repeat(2) { _ -> setup.press("next") } }
        fun has(d: String) = rule.onAllNodes(androidx.compose.ui.test.hasContentDescription(d, substring = true), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        for (c in 1..2) { on { it.change { s -> s.copy(controller = c) } }; settle(300); val next = setup.focus.places["next"]!!
            for (w in listOf<() -> Window>({ app.pinQuestion() }, { LearnWindow(app) })) { on { it.show(w()) }; settle(400); assertFalse(app.windowHints); assertTrue(app.setupRow); assertFalse("no hints", has("A, Select") || has("B, Back")); val t = app.top!!; assertTrue("$c ${t.javaClass.simpleName}", (if (t is LearnWindow) rule.onAllNodes(androidx.compose.ui.test.hasText("Cancel"), useUnmergedTree = true).fetchSemanticsNodes().map { it.boundsInRoot } else t.focus.places.values).let { l -> l.isNotEmpty() && l.all { it.bottom + 20 * u <= next.top } }); on { it.closeAll() }; app.learning = null; settle(300) }
            on { it.show(CombinationWindow(it, CombinationWindow.Job.SET)) }; settle(400); assertEquals("the combination's hints, where there is a bar", app.showsHints, has("Hold to leave")); assertEquals("they or the buttons, never both", !app.showsHints, app.setupRow)
            if (app.setupRow) assertTrue("above Next", rule.onAllNodes(androidx.compose.ui.test.hasText("Cancel"), useUnmergedTree = true).fetchSemanticsNodes().single().boundsInRoot.bottom + 20 * u <= next.top)
            on { it.top!!.back() }; settle(300); assertTrue(app.setupRow); assertTrue(app.top is SetupScreen); assertNull(app.entering) } }
    @Test fun windowsInsideTheSetup() = windowsInside()
    @Test @Config(qualifiers = SQUARE) fun windowsInsideTheSetupOnASquareScreen() = windowsInside()
    @Test @Config(qualifiers = SMALL) fun windowsInsideTheSetupOnASmallScreen() = windowsInside()
    @Test @Config(qualifiers = PHONE) fun windowsInsideTheSetupOnAPhone() = windowsInside()
    /** Down leads from the step to its buttons and up back again; the focus is always on something that is drawn. */
    private fun ways() { keeper.root = false; device.over = false; device.notes = false; device.hearth = true; make { it.copy(setupDone = false, tourDone = false, confirmLetter = "", controller = 1) }; app.link.take(hearth); app.start(); show { Root(app) }; fun low() = at in setOf("next", "back", "done", "skip")
        for (step in SetupScreen.Step.entries) { assertEquals(step, setup.step); val f = setup.focus; assertTrue("$step: $at", at in f.places); var n = 0; while (!low()) { press(Btn.DOWN); assertTrue("$step: $at isn't drawn", at in f.places); assertTrue("$step: down never comes to the buttons", n++ < 9) }
            if (f.places.keys.any { it !in setOf("next", "back", "done", "skip") }) { press(Btn.UP); assertFalse("$step: up leads back", low()) }; if (step != SetupScreen.Step.READY) on { setup.press("next") } }
        keeper.root = true; device.over = true; on { it.askRoot(true); it.back() }; assertEquals("try", at); press(Btn.DOWN); assertTrue(low()); press(Btn.UP); assertEquals("try", at) }
    @Test fun theWays() = ways()
    @Test @Config(qualifiers = SQUARE) fun theWaysOnASquareScreen() = ways()
    @Test @Config(qualifiers = SMALL) fun theWaysOnASmallScreen() = ways()
    @Test @Config(qualifiers = PHONE) fun theWaysOnAPhone() = ways()

    // ---- a phone held upright, however narrow ----
    private val low = setOf("next", "back", "done", "skip")
    /** Every step, every word, with and without a controller, beside Android's bar and an open keyboard. */
    private fun narrowly() { keeper.root = false; device.over = false; device.notes = false; device.hearth = true; make { it.copy(setupDone = false, tourDone = false, confirmLetter = "A", controller = 2) }; app.link.take(hearth); app.start(); lateinit var view: android.view.View; show { view = androidx.compose.ui.platform.LocalView.current; Root(app) }
        val screen = rule.onRoot().fetchSemanticsNode().boundsInRoot; val bad = ArrayList<String>()
        fun insets(bar: Int, keys: Int) { rule.runOnUiThread { val t = androidx.core.view.WindowInsetsCompat.Type.navigationBars(); val k = androidx.core.view.WindowInsetsCompat.Type.ime(); androidx.core.view.ViewCompat.dispatchApplyWindowInsets(view, androidx.core.view.WindowInsetsCompat.Builder().setInsets(t, androidx.core.graphics.Insets.of(0, 0, 0, bar)).setInsets(k, androidx.core.graphics.Insets.of(0, 0, 0, keys)).setVisible(t, bar > 0).setVisible(k, keys > 0).build()) }; settle(400) }
        fun look(at: String, under: Int = 0) { val p = setup.focus.places; val line = p.filterKeys { it in low }; if (line.isEmpty()) bad += "$at: no buttons"
            line.forEach { (id, r) -> if (r.left < screen.left || r.right > screen.right || r.bottom > screen.bottom - under + 1) bad += "$at: $id at $r, screen $screen, $under covered"; if (r.height < 40 * u) bad += "$at: $id is ${r.height / u} high" }
            if (line.values.map { it.top }.distinct().size > 1) bad += "$at: the buttons don't stand in one line"
            rule.onAllNodes(SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced }.forEach { t -> val r = ArrayList<androidx.compose.ui.text.TextLayoutResult>(); t.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!(r); r.firstOrNull()?.let { if ((0 until it.lineCount).any(it::isLineEllipsized) || it.size.height < it.multiParagraph.height - 1.5f || (0 until it.lineCount).any { l -> it.getLineRight(l) - it.getLineLeft(l) > it.size.width + 1.5f }) bad += "$at: “${it.layoutInput.text}” is cut" } } }
        for (step in SetupScreen.Step.entries) { assertEquals(step, setup.step); on { it.change { s -> s.copy(controller = 2) } }; settle(300); look("$step"); val id = if (setup.exists("next")) "next" else "skip"; on { setup.focus.at = id }; settle(200); val before = setup.focus.places[id]!!
            on { it.change { s -> s.copy(controller = 1) } }; settle(400); look("$step, with a controller"); assertEquals("$step: the focus stays", id, at); assertEquals("$step: and so does the button", before, setup.focus.places[id]!!)
            val bar = (48 * u).toInt(); val keys = (260 * u).toInt(); insets(bar, 0); look("$step, over Android's bar", bar); insets(bar, keys); look("$step, over the keyboard", keys); assertEquals(id, at); insets(0, 0); assertEquals("$step: back again", before, setup.focus.places[id]!!)
            if (step != SetupScreen.Step.READY) on { setup.press("next") } }
        assertTrue(bad.distinct().joinToString("\n"), bad.isEmpty()) }
    @Test @Config(qualifiers = "w360dp-h780dp-port-xhdpi") fun aPhone360Wide() = narrowly()
    @Test @Config(qualifiers = "w411dp-h891dp-port-xhdpi") fun aPhone411Wide() = narrowly()
}
