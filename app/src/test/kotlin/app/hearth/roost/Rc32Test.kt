package app.hearth.roost

import android.view.KeyEvent.KEYCODE_BUTTON_A
import android.view.KeyEvent.KEYCODE_BUTTON_B
import app.hearth.roost.firelight.*
import app.hearth.roost.ui.*
import org.junit.Assert.*
import org.junit.Test
import org.robolectric.annotation.Config

/** The round 0.3.0-rc32: Roost closes when B is let go, the second line of "Learn the confirm button", and the height of the cards. */
class Rc32Test : Shots() {
    private val leaving by lazy { Leaving(app) }
    /** As `MainActivity` does it: B that isn't kept for its release acts at once. */
    private fun down(code: Int = KEYCODE_BUTTON_B) { on { if (!leaving.down(code)) it.press(Btn.B) }; settle() }
    private fun up(code: Int = KEYCODE_BUTTON_B, canceled: Boolean = false) { on { leaving.up(code, canceled) }; settle() }
    private fun stays(what: String) = assertFalse(what, device.left)

    @Test fun closesWhenItIsLetGo() { open(); sounds.heard.clear(); down(); stays("B is down"); assertEquals("nothing sounds yet", emptyList<FireSound>(), sounds.heard.toList()); up(); assertTrue("let go", device.left); assertEquals(listOf(FireSound.Back), sounds.heard.toList()); device.left = false; up(); stays("one press closes once") }
    @Test fun onlyAPressThatBeganHere() { open(); up(); stays("it went down in another app"); down(); on { leaving.forget() }; up(); stays("Roost was away meanwhile"); down(); up(canceled = true); stays("Android cancelled it"); up(); stays("and it is forgotten"); down(); up(KEYCODE_BUTTON_A); stays("another button"); up(); assertTrue(device.left) }
    /** A page or a window closes as before, when B goes down, and the rest of that press does nothing. */
    @Test fun pagesAndWindowsAsBefore() { open(); on { it.open(SettingsPage(it, 3)) }; down(); assertTrue("closed at once", app.top is SettingsHome); up(); stays("the same press"); on { it.show(AboutWindow(it)) }; down(); assertTrue(app.overlays.isEmpty()); up(); stays("nor after a window"); down(); on { it.show(AboutWindow(it)) }; up(); stays("a window came meanwhile"); assertEquals(1, app.overlays.size) }
    @Test fun theSetup() { open({ it.copy(setupDone = false, tourDone = false) }); assertTrue(app.top is SetupScreen); down(); stays("the first step"); up(); assertTrue(device.left); device.left = false
        on { it.top!!.press("next") }; down(); assertEquals("a step back at once", SetupScreen.Step.WELCOME, (app.top as SetupScreen).step); up(); stays("the same press") }
    @Test fun theSetupAgain() { open(); on { it.open(SetupScreen(it)) }; down(); assertTrue("back to the settings at once", app.top is SettingsHome); up(); stays("the same press") }
    @Test fun theSplash() { open(); on { a -> a.splash = true; assertFalse("B isn't kept", leaving.down(KEYCODE_BUTTON_B)); a.press(Btn.B); assertFalse("it ends the splash at once", a.splash); leaving.up(KEYCODE_BUTTON_B, false) }; stays("and nothing more") }
    /** Android's own back and a finger on the hint don't wait. */
    @Test fun androidsBack() { open(); on { it.top!!.back() }; assertTrue(device.left) }

    @Test fun theLearnRow() { device.hearth = true; make { it.copy(controller = 1) }; fun row() = app.settingsPages().flatMap { it.rows }.single { it.id == "learn" }
        assertEquals("Learn the confirm button", row().title); assertEquals("Press here, then the button you use", row().sub); assertTrue(row().about, row().about.startsWith("Press the button you want to confirm with"))
        app.change { it.copy(hearthButtons = true) }; app.link.take(hearth); assertTrue("Hearth sets it", row().locked); assertNull("and the row is as it was", row().sub) }

    /** The cards are as high as before in every shape, whatever Android's letters are: Roost has sizes of its own. */
    private fun cards() { org.robolectric.RuntimeEnvironment.setFontScale(2f); try { open({ it.copy(controller = 1) }); for (i in 0..5) { on { it.top!!.focus.at = "card:$i" }; val r = app.top!!.focus.places["card:$i"]!!; assertEquals("card $i", 138f, r.height / u, 1f) } } finally { org.robolectric.RuntimeEnvironment.setFontScale(1f) } }
    @Test fun cardsWide() = cards(); @Test @Config(qualifiers = SQUARE) fun cards43() = cards(); @Test @Config(qualifiers = EVEN) fun cardsSquare() = cards(); @Test @Config(qualifiers = PHONE) fun cardsPhone() = cards(); @Test @Config(qualifiers = PHONE_SIDE) fun cardsSide() = cards()
}
