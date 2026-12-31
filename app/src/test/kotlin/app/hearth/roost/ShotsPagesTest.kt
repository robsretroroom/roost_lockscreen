package app.hearth.roost

import app.hearth.roost.guard.GuardState
import app.hearth.roost.guard.Place
import app.hearth.roost.ui.*
import androidx.compose.ui.test.onRoot
import org.junit.Test
import org.robolectric.annotation.Config

/** Pictures of the setup, the splash, the tour and all settings, in Dark, AMOLED and Light. */
class ShotsPagesTest : Shots() {
    private val themes = listOf("Dark" to "", "AMOLED" to "_amoled", "Light" to "_light")
    private fun setup(name: String, theme: String, step: Int, ready: Boolean = true, worked: Boolean = false, pad: Boolean = false) { device.hearth = true; keeper.root = ready; device.over = ready; device.notes = ready; make { it.copy(theme = theme, setupDone = false, setupStep = step, confirmLetter = "A", controller = if (pad) 1 else 2) }; app.link.take(hearth.copy(confirm = "")); app.start(); app.askRoot(true); if (worked) (app.screen as SetupScreen).press("try"); show { Root(app) }; settle(4000); shot(name) }
    @Test fun setup1() = setup("setup1", "Dark", 0); @Test fun setup1Amoled() = setup("setup1_amoled", "AMOLED", 0); @Test fun setup1Light() = setup("setup1_light", "Light", 0)
    @Test fun setup2Open() { keeper.root = false; setup("setup2_open", "Dark", 1, false) }
    @Test fun setup2() = setup("setup2", "Dark", 1); @Test fun setup2Amoled() = setup("setup2_amoled", "AMOLED", 1); @Test fun setup2Light() = setup("setup2_light", "Light", 1)
    @Test fun setup2Pin() { device.pin = true; setup("setup2_pin", "Dark", 1) }
    @Test fun setup3() = setup("setup3", "Dark", 2); @Test fun setup3Amoled() = setup("setup3_amoled", "AMOLED", 2); @Test fun setup3Light() = setup("setup3_light", "Light", 2)
    @Test fun setup4Try() = setup("setup4_try", "Dark", 3); @Test fun setup4Missing() = setup("setup4_missing", "Dark", 3, false)
    @Test fun setup4() = setup("setup4", "Dark", 3, worked = true); @Test fun setup4Amoled() = setup("setup4_amoled", "AMOLED", 3, worked = true); @Test fun setup4Light() = setup("setup4_light", "Light", 3, worked = true)
    // by touch are the ones above; with a controller "Back" shows the key that goes back
    @Test fun setup1Pad() = setup("setup1_pad", "Dark", 0, pad = true); @Test fun setup2Pad() = setup("setup2_pad", "Dark", 1, pad = true); @Test fun setup3Pad() = setup("setup3_pad", "Dark", 2, pad = true); @Test fun setup4Pad() = setup("setup4_pad", "Dark", 3, worked = true, pad = true)
    @Test @Config(qualifiers = SQUARE) fun setup2Square() = setup("setup2_43", "Dark", 1)
    @Test @Config(qualifiers = SQUARE) fun setup2SquarePad() = setup("setup2_43_pad", "Dark", 1, pad = true)
    @Test @Config(qualifiers = EVEN) fun setup2Even() = setup("setup2_square", "Dark", 1)
    @Test @Config(qualifiers = EVEN) fun setup2EvenPad() = setup("setup2_square_pad", "Dark", 1, pad = true)
    @Test @Config(qualifiers = PHONE) fun setup2Phone() = setup("setup2_phone", "Dark", 1)
    @Test @Config(qualifiers = PHONE) fun setup2PhonePad() = setup("setup2_phone_pad", "Dark", 1, pad = true)
    @Test @Config(qualifiers = PHONE_SIDE) fun setup2Side() = setup("setup2_phone_side", "Dark", 1)
    @Test @Config(qualifiers = PHONE_SIDE) fun setup2SidePad() = setup("setup2_phone_side_pad", "Dark", 1, pad = true)
    /** Windows inside the setup: no hints, and only the combination keeps its own. */
    private fun inside(name: String) { make { it.copy(setupDone = false, tourDone = false, setupStep = 1, confirmLetter = "A", controller = 1) }; app.start(); show { Root(app) }; on { it.askRoot(true); it.show(it.pinQuestion()) }; shot("setup_window$name"); on { it.closeAll(); (it.screen as SetupScreen).press("next"); it.show(CombinationWindow(it, CombinationWindow.Job.SET)); it.tap(Place.UP) }; shot("setup_combination$name") }
    @Test fun windowInTheSetup() = inside(""); @Test @Config(qualifiers = SQUARE) fun windowInTheSetupSquare() = inside("_43"); @Test @Config(qualifiers = PHONE) fun windowInTheSetupPhone() = inside("_phone")
    @Test fun setup2Skip() { make { it.copy(setupDone = false, tourDone = false, setupStep = 1, confirmLetter = "A", controller = 2) }; keeper.root = true; device.over = true; device.notes = false; app.start(); show { Root(app) }; on { it.askRoot(true) }; shot("setup2_skip") }
    /** The confirm button before it is learned, as a card and as a row, and the question for its letter: an ember on the current one, a coal on the other. */
    private fun confirm(end: String, there: Boolean) { device.hearth = there; make { it.copy(setupDone = false, tourDone = false, confirmLetter = "", controller = 1) }; if (there) app.link.take(hearth.copy(confirm = "")); app.start(); show { Root(app) }; shot("setup1_confirm$end"); on { (it.screen as SetupScreen).press("confirm") }; shot("window_learn$end"); on { it.learning!!(false) }; shot("window_letter$end"); on { it.top!!.press("c:0") }; settle(4000); shot("setup1_confirmed$end") }
    @Test fun confirmCard() = confirm("", false); @Test @Config(qualifiers = PHONE) fun confirmRowPhone() = confirm("_phone", true); @Test @Config(qualifiers = SQUARE) fun confirmCardSquare() = confirm("_43", false)
    @Test @Config(qualifiers = PHONE) fun tourPhone() { open({ it.copy(tourDone = false, controller = 2) }); shot("tour1_phone"); press(Btn.A); shot("tour2_phone") }
    @Test @Config(qualifiers = PHONE) fun tourPhonePad() { open({ it.copy(tourDone = false, controller = 1) }); shot("tour1_phone_pad"); press(Btn.A); shot("tour2_phone_pad") }
    /** "About this setting", 244 wide, on the smallest screen that shows it: the longest of the texts. */
    @Test @Config(qualifiers = SMALL) fun aboutOnTheSmallestScreen() { open({ it.copy(controller = 1) }); on { it.open(SettingsPage(it, 1)); it.top!!.focus.at = "home" }; shot("settings_combination_small") }
    /** Held upright with a real camera cutout, higher than 32: the header stands directly below the strip, and a window keeps clear of it. */
    @Test @Config(qualifiers = PHONE) fun underTheCamera() { make(); app.start(); lateinit var view: android.view.View; show { view = androidx.compose.ui.platform.LocalView.current; Root(app) }; val high = (50 * u).toInt(); val w = rule.onRoot().fetchSemanticsNode().size.width; cutout(view, high, w / 2 - 30, w / 2 + 30)
        fun top(text: String) = rule.onAllNodes(androidx.compose.ui.test.hasText(text), useUnmergedTree = true).fetchSemanticsNodes().minOf { it.boundsInRoot.top }
        shot("camera_settings"); val header = top("Settings"); org.junit.Assert.assertTrue("the header is clear of the camera and directly below it: ${header / u}", header >= high && header < high + 56 * u)
        val strip = rule.onAllNodes(androidx.compose.ui.test.hasText("21:47"), useUnmergedTree = true).fetchSemanticsNodes().single().boundsInRoot; org.junit.Assert.assertEquals("28 from the side", 28f, strip.left / u, 1f); org.junit.Assert.assertTrue("inside the strip", strip.bottom <= high)
        on { it.show(ChangesWindow(it, "# Changelog\n\n## ${it.version}\n**Firelight:** a window as high as the screen.\n\n" + (1..40).joinToString("\n") { n -> "- Point $n: " + "this window needs all the room there is. ".repeat(5).trim() })) }; shot("camera_window"); val t = top("What changed"); org.junit.Assert.assertTrue("the window fills the height, clear of the camera and close to it: ${t / u}", t >= high && t < high + 60 * u) }
    @Test @Config(qualifiers = PHONE) fun setup3Phone() = setup("setup3_phone", "Dark", 2)

    private fun splash(name: String, t: Float, theme: String = "Dark") { open({ it.copy(theme = theme) }, splash = t); shot(name) }
    @Test fun splashAsleep() = splash("splash_14", 14f); @Test fun splashLight() = splash("splash_36", 36f); @Test fun splashCrow() = splash("splash_54", 54f); @Test fun splashAwake() = splash("splash_78", 78f); @Test fun splashAmoled() = splash("splash_78_amoled", 78f, "AMOLED"); @Test fun splashOnLight() = splash("splash_78_light", 78f, "Light")

    private fun page(i: Int, name: String) { keeper.state = GuardState(on = true, before = "on"); device.hearth = true; if (i == 1) keeper.combination.save(List(5) { Place.UP }); make(); app.link.take(hearth); app.start(); app.askRoot(false); show { Root(app) }
        for ((t, end) in themes) { on { a -> a.goHome(); a.change { it.copy(theme = t) }; if (i >= 0) a.open(SettingsPage(a, i)) }; shot(name + end) } }
    @Test fun home() = page(-1, "settings"); @Test fun lockscreen() = page(0, "settings_lock"); @Test fun combination() = page(1, "settings_combination"); @Test fun hearthPage() = page(2, "settings_hearth"); @Test fun look() = page(3, "settings_look"); @Test fun controls() = page(4, "settings_controls"); @Test fun system() = page(5, "settings_system")
    @Test fun systemEnd() { open(); on { it.open(SettingsPage(it, 5)) }; repeat(13) { press(Btn.DOWN) }; shot("settings_system_end") }
    @Test fun turnedOff() { keeper.state = GuardState(why = "ROOT"); open(); on { it.open(SettingsPage(it, 0)) }; shot("settings_lock_off") }
    @Test @Config(qualifiers = PHONE) fun homePhone() { open(); shot("settings_phone") }
    @Test @Config(qualifiers = SQUARE) fun lockSquare() { open(); on { it.open(SettingsPage(it, 0)) }; shot("settings_lock_43") }
    @Test fun licences() { open(); on { it.open(LicencesScreen(it, it.licences())) }; shot("licences") }
    /** On a narrow screen the list comes first, and a text has a page of its own. */
    private fun narrowLicences(end: String) { open({ it.copy(controller = 1) }); on { it.open(LicencesScreen(it, it.licences())) }; repeat(3) { press(Btn.DOWN) }; shot("licences_$end"); press(Btn.A); shot("licence_$end") }
    @Test @Config(qualifiers = SQUARE) fun licencesSquare() = narrowLicences("43")
    @Test @Config(qualifiers = PHONE) fun licencesPhone() = narrowLicences("phone")
    /** What Hearth sets, with the focus on a theme and on a colour. */
    @Test fun lookByHearth() { device.hearth = true; make { it.copy(matchHearth = true, hearthButtons = true) }; app.link.take(hearth); app.start(); show { Root(app) }; on { it.open(SettingsPage(it, 3)) }; shot("settings_look_hearth"); repeat(4) { press(Btn.DOWN) }; press(Btn.RIGHT); shot("settings_look_hearth_colour") }
    @Test fun lookEnd() { open(); on { it.open(SettingsPage(it, 3)) }; repeat(10) { press(Btn.DOWN) }; shot("settings_look_end") }
    @Test fun tour() { open({ it.copy(tourDone = false) }); for (i in 1..5) { settle(500); shot("tour$i"); press(Btn.A) } }
    private fun tourFits(end: String, cards: IntRange, pad: Int = 1) { open({ it.copy(tourDone = false, controller = pad) }); for (i in 1..5) { settle(500); if (i in cards) shot("tour${i}_$end"); press(Btn.A) } }
    @Test @Config(qualifiers = SQUARE) fun tourSquare() = tourFits("43", 2..5)
    @Test @Config(qualifiers = SQUARE) fun tourSquareTouch() = tourFits("43_touch", 4..4, 2)
    @Test @Config(qualifiers = EVEN) fun tourEven() = tourFits("square", 2..5)
    @Test @Config(qualifiers = SMALL) fun tourSmall() = tourFits("small", 4..5)
    @Test fun tourLight() { open({ it.copy(tourDone = false, theme = "Light") }); press(Btn.A); shot("tour2_light") }
    @Test fun windows() { open(); on { it.show(it.pinQuestion()) }; shot("window_pin"); on { it.closeAll(); it.show(CombinationWindow(it, CombinationWindow.Job.SET)); it.tap(Place.UP); it.tap(Place.UP) }; shot("window_combination"); on { repeat(3) { _ -> it.tap(Place.UP) } }; shot("window_combination_confirm"); on { it.entering!!(null); repeat(5) { _ -> it.tap(Place.UP) } }; shot("window_combination_again"); on { it.entering = null; it.closeAll(); it.show(ChangesWindow(it, it.changesText()!!)) }; shot("window_changes"); on { it.closeAll(); it.show(AboutWindow(it)) }; shot("window_about"); on { it.closeAll(); it.show(CrashScreen(it, "x")) }; shot("window_crash"); on { it.closeAll(); it.show(SliderWindow(it, "Background blur", 12, 30, 1, "") {}) }; shot("window_blur") }
    @Test fun wallpaperRows() { open({ it.copy(wallpaper = "x") }); on { it.open(SettingsPage(it, 0)) }; repeat(6) { press(Btn.DOWN) }; shot("settings_lock_picture") }
}
