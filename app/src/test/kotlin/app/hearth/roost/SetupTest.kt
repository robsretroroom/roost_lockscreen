package app.hearth.roost

import app.hearth.roost.guard.Place
import app.hearth.roost.ui.*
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
    @Test fun withAPin() { device.pin = true; fresh(); on { it.askRoot(true); setup.press("next") }; assertTrue(setup.exists("pin")); on { setup.press("pin") }; assertTrue(app.top is Question); press(Btn.A); assertEquals(1, device.security); on { setup.press("next"); setup.press("next") }; assertFalse("nothing to try", setup.exists("try")); assertEquals("back", at); assertTrue(setup.exists("skip")) }
    @Test fun aCombinationInTheSetup() { fresh(); on { setup.press("next"); setup.press("next"); setup.press("combination") }; assertTrue(app.top is CombinationWindow); val l = List(4) { Place.UP }; on { a -> repeat(2) { l.forEach { p -> a.tap(p) }; a.entering!!(null) } }; assertTrue(app.hasCombination); assertTrue(app.top is SetupScreen) }
    @Test fun againFromTheSettings() { open(); on { it.open(SetupScreen(it)) }; press(Btn.B); assertTrue(app.top is SettingsHome); on { it.open(SetupScreen(it)); repeat(3) { _ -> setup.press("next") }; setup.press("try"); setup.press("done") }; assertEquals("the splash plays each time the setup is finished", 1, sounds.splashed); on { it.endSplash() }; assertTrue("the tour doesn't start again by itself", app.top is SettingsHome) }
    @Test fun noSplashWhenLeftEarlyOrWithoutAnimations() { open(); on { it.open(SetupScreen(it)); repeat(3) { _ -> setup.press("next") }; setup.press("skip") }; assertEquals("left early", 0, sounds.splashed); on { it.change { s -> s.copy(animations = false) }; it.open(SetupScreen(it)); repeat(3) { _ -> setup.press("next") }; setup.press("try"); setup.press("done") }; assertEquals("without animations", 0, sounds.splashed); assertTrue(app.top is SettingsHome) }
    /** On 4:3 the first press brings the hints: Next stays where it is and keeps the focus. */
    @Test @Config(qualifiers = SQUARE) fun nextStaysInPlace() { make { it.copy(setupDone = false, tourDone = false, confirmLetter = "A", controller = 2) }; app.start(); show { Root(app) }; on { setup.press("next"); setup.focus.at = "next" }; assertFalse(app.controller); val before = setup.focus.places["next"]!!; val back = setup.focus.places["back"]!!; on { it.change { s -> s.copy(controller = 1) } }; settle(400); assertTrue(app.controller); assertEquals("next", at); assertEquals(before, setup.focus.places["next"]!!); assertEquals(back, setup.focus.places["back"]!!) }
    /** Down leads from the step to its buttons and up back again; the focus is always on something that is drawn. */
    private fun ways() { keeper.root = false; device.over = false; device.notes = false; device.hearth = true; make { it.copy(setupDone = false, tourDone = false, confirmLetter = "", controller = 1) }; app.link.take(hearth); app.start(); show { Root(app) }; fun low() = at in setOf("next", "back", "done", "skip")
        for (step in SetupScreen.Step.entries) { assertEquals(step, setup.step); val f = setup.focus; assertTrue("$step: $at", at in f.places); var n = 0; while (!low()) { press(Btn.DOWN); assertTrue("$step: $at isn't drawn", at in f.places); assertTrue("$step: down never comes to the buttons", n++ < 9) }
            if (f.places.keys.any { it !in setOf("next", "back", "done", "skip") }) { press(Btn.UP); assertFalse("$step: up leads back", low()) }; if (step != SetupScreen.Step.READY) on { setup.press("next") } }
        keeper.root = true; device.over = true; on { it.askRoot(true); it.back() }; assertEquals("try", at); press(Btn.DOWN); assertTrue(low()); press(Btn.UP); assertEquals("try", at) }
    @Test fun theWays() = ways()
    @Test @Config(qualifiers = SQUARE) fun theWaysOnASquareScreen() = ways()
    @Test @Config(qualifiers = SMALL) fun theWaysOnASmallScreen() = ways()
    @Test @Config(qualifiers = PHONE) fun theWaysOnAPhone() = ways()
}
