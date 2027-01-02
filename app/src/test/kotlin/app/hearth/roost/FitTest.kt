package app.hearth.roost

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import app.hearth.roost.firelight.*
import app.hearth.roost.guard.Place
import app.hearth.roost.ui.*
import org.junit.Assert.*
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/** Nothing is cut off, nothing touches, everything can be reached. */
class FitTest : Shots() {
    private val sources = File("src/main/kotlin").walk().filter { it.extension == "kt" }.toList()
    private fun SemanticsNodeInteraction.text(): TextLayoutResult { val r = ArrayList<TextLayoutResult>(); fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(r); return r.first() }

    /** Every minute of twelve hours, beside the card: its lines as wide as the letters really are, and clear of card, header and bar. */
    private fun clock(words: Boolean) { make { it.copy(words = words) }; var t by mutableStateOf(NOW); val m = LockModel(PlayLock(keeper.combination), keeper.combination, game("The Legend of the Lantern Valley and the Long Way Home"), null, null); val cal = java.util.Calendar.getInstance()
        rule.setContent { CompositionLocalProvider(LocalClock provides ("10:47 PM" to 100), LocalNow provides t) { LockScreen(app, m, { 0 }, still = null) } }; settle()
        val card = rule.onNodeWithTag("card", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot; val screen = rule.onRoot().fetchSemanticsNode().boundsInRoot; assertTrue("the card is there", card.right <= screen.right - 27 * u); var widest = 0f; var highest = 0f
        for (h in 0..11) for (min in 0..59 step if (words) 1 else 5) { if (words && min % 5 !in setOf(0, 1, 4)) continue; cal.timeInMillis = NOW; cal.set(java.util.Calendar.HOUR_OF_DAY, h + 12); cal.set(java.util.Calendar.MINUTE, min); rule.runOnUiThread { t = cal.timeInMillis }; rule.waitForIdle()
            val n = rule.onNodeWithTag("clock", useUnmergedTree = true).onChildAt(1); val b = n.fetchSemanticsNode().boundsInRoot; val l = n.text(); val say = l.layoutInput.text.text; val wide = (0 until l.lineCount).maxOf { l.getLineRight(it) }; widest = maxOf(widest, wide); highest = maxOf(highest, b.height)
            assertTrue("$say is cut off: $wide in ${b.width}", wide <= b.width + 1); assertEquals(say, if (words) say.lines().size else 1, l.lineCount); assertTrue("$say touches the card: ${b.left + wide} of ${card.left}", b.left + wide <= card.left - 12 * u)
            val day = rule.onNodeWithTag("clock", useUnmergedTree = true).onChildAt(0).fetchSemanticsNode().boundsInRoot; assertTrue("$say reaches the header", day.top >= 56 * u); assertTrue("$say reaches the bar", b.bottom <= screen.bottom - 56 * u); assertTrue(day.bottom <= b.top + 1) }
        println("CLOCK words=$words widest ${widest / u} of ${(card.left / u) - 28}, highest ${highest / u}") }
    @Test fun everyTimeInWordsBesideTheCard() = clock(true)
    @Test fun everyTimeInNumbersBesideTheCard() = clock(false)
    @Test @Config(qualifiers = "w960dp-h540dp-land-mdpi") fun everyTimeOnTheG2() = clock(true)

    // ---- the ring ----
    @Test fun theRingIsAsDecided() { assertEquals(52f, FireHoldSpec.RING.value); assertEquals(3f, FireHoldSpec.THICK.value); assertEquals(900f, LockModel.FULL_MS); assertEquals(300f, LockModel.EMPTY_MS); assertEquals(72f, FireType.CLOCK_WORDS.value); assertEquals(140f, FireType.CLOCK_NUMBERS.value) }
    /** A finger on the hint holds it as the button does. */
    @Test fun aFingerOnTheHint() { make(); val w = PlayLock(keeper.combination); val m = LockModel(w, keeper.combination, null, null, NoPlay.NO_GAME); w.time += 100; show { LockScreen(app, m, { w.time }) }; /* the bar measures its hints once beforehand, without placing them: the one on the screen counts */ val all = rule.onAllNodes(hasContentDescription("A, Hold to unlock"), useUnmergedTree = true); val nodes = all.fetchSemanticsNodes(); val hint = all[nodes.indexOfFirst { it.layoutInfo.isPlaced }]
        rule.mainClock.autoAdvance = false; hint.performTouchInput { down(center) }; settle(500); assertTrue("${m.share}", m.share in 0.3f..0.9f); hint.performTouchInput { up() }; settle(600); assertEquals(0f, m.share); hint.performTouchInput { down(center) }; settle(1200); assertEquals(LockModel.Phase.DONE, m.phase); assertEquals(1, w.free); hint.performTouchInput { up() }; settle(100); assertEquals(1, w.left) }

    /** The hints change while the screen is there: to the combination, back, and to the open lockscreen. */
    @Test fun theHintsChangeWhileItShows() { val mine = List(4) { Place.UP }; keeper.combination.save(mine); make(); val w = PlayLock(keeper.combination); val m = LockModel(w, keeper.combination, game(), null, null); w.time += 100; rule.mainClock.autoAdvance = false; show { LockScreen(app, m, { w.time }) }
        fun hold(p: Place, b: Btn) { rule.runOnUiThread { w.time += 10; m.press(p, b, w.time) }; settle(1200); rule.runOnUiThread { m.release(p) }; settle(100) }
        hold(Place.SOUTH, Btn.A); assertEquals(LockModel.Phase.COMBINATION, m.phase); rule.onAllNodes(hasContentDescription("B, Hold to go back"), useUnmergedTree = true).onFirst().assertExists(); hold(Place.EAST, Btn.B); assertEquals(LockModel.Phase.REST, m.phase); rule.onAllNodes(hasContentDescription("X, Hold to play"), useUnmergedTree = true).onFirst().assertExists(); hold(Place.SOUTH, Btn.A); rule.runOnUiThread { mine.forEach { w.time += 10; m.press(it, null, w.time); m.release(it) } }; settle(300); assertEquals(1, w.left) }

    // ---- every window ----
    private val json = """[{"tag_name":"v0.10.10","body":"**Small things.** Read this first.\n\n- The lockscreen comes up faster when the screen goes off and on again.\n- The settings say how long the combination is.\n- Two small fixes.\n- And more.","assets":[{"name":"Roost-0.10.10.apk","browser_download_url":"https://x/a.apk"},{"name":"Roost-0.10.10.apk.sha256","browser_download_url":"https://x/a.apk.sha256"}]}]"""
    private fun windows(a: App): List<Pair<String, () -> Window>> = listOf("Question" to { a.pinQuestion() }, "Choose, time" to { Choose(a, "Time", listOf("Words", "Numbers"), 0, listOf("“Just past quarter to ten”", "“21:47”")) {} }, "Choose, theme" to { Choose(a, "Theme", THEMES, 1) {} }, "UpdateQuestion" to { UpdateQuestion(a) }, "ChangesWindow" to { ChangesWindow(a, a.changesText()!!) }, "LearnWindow" to { LearnWindow(a) }, "SliderWindow" to { SliderWindow(a, "Sound volume", 60) {} }, "AboutWindow" to { AboutWindow(a) }, "CombinationWindow, set" to { CombinationWindow(a, CombinationWindow.Job.SET) }, "CombinationWindow, remove" to { CombinationWindow(a, CombinationWindow.Job.REMOVE) })
    private fun fit(controller: Int) { keeper.combination.save(List(8) { Place.UP }); open({ it.copy(controller = controller) }); on { it.updates.fetch = { json }; it.updates.check(true) }; on { it.closeAll() }; val bad = ArrayList<String>(); val screen = rule.onRoot().fetchSemanticsNode().boundsInRoot; val all = windows(app); val row = Regex("[cl]:\\d+|bar")
        for ((n, make) in all) { lateinit var w: Window; on { w = make(); it.show(w) }; val floor = screen.bottom - if (app.showsHints) 56 * u else 0f
            fun look(at: String) { val p = w.focus.places; p.filterKeys { !row.matches(it) }.forEach { (id, r) -> if (r.height < 44 * u - 1.5f) bad += "$n, $at: the button $id is ${r.height / u} high"; if (r.top < screen.top || r.bottom > floor + 1 || r.left < screen.left || r.right > screen.right) bad += "$n, $at: $id isn't on the screen" }
                if (w !is CombinationWindow && w !is LearnWindow) { val lit = p[w.focus.at]; if (lit == null) bad += "$n, $at: the focus is on ${w.focus.at}, which isn't there" else if (lit.top < screen.top - 1 || lit.bottom > floor + 1) bad += "$n, $at: ${w.focus.at} has the focus and isn't on the screen" } }
            look("opened"); rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes().forEach { t -> val r = ArrayList<TextLayoutResult>(); t.config[SemanticsActions.GetTextLayoutResult].action!!(r); r.firstOrNull()?.let { if (it.size.height < it.multiParagraph.height - 1.5f) bad += "$n: “${it.layoutInput.text}” is cut off" } }
            repeat(8) { press(Btn.DOWN); look("down $it") }; repeat(8) { press(Btn.UP); look("up $it") }; on { it.learning = null; it.entering = null; it.closeAll() } }
        assertTrue(bad.distinct().take(30).joinToString("\n"), bad.isEmpty())
        val known = all.map { it.first.substringBefore(',') }.toSet(); assertEquals("a new window has to be added above", sources.flatMap { f -> Regex("""class (\w+)\(.*\) : Window\(app""").findAll(f.readText()).map { it.groupValues[1] } }.toSet(), known) }
    @Test @Config(qualifiers = SMALL) fun everyWindowOnTheSmallestScreen() = fit(1)
    @Test @Config(qualifiers = SMALL_PHONE) fun everyWindowOnASmallPhone() = fit(0)

    /** No card of the tour covers what it speaks of: with the controller and by touch, with the short texts and those with Hearth and a combination. */
    private fun tour() { val bad = ArrayList<String>(); device.hearth = true; open({ it.copy(controller = 1) }) { it.link.take(hearth) }; val screen = rule.onRoot().fetchSemanticsNode().boundsInRoot
        for (mine in listOf(false, true)) for (pad in 1..2) { if (mine) keeper.combination.save(List(4) { Place.UP }); on { it.closeAll(); it.change { s -> s.copy(controller = pad) }; it.startTour() }; val floor = screen.bottom - if (app.showsHints) 56 * u else 0f
            for (i in 0..4) { settle(600); val t = app.top as Tour; assertEquals(i, t.step); val n = "card ${i + 1}, ${if (pad == 1) "controller" else "touch"}"; val inside = hasAnyAncestor(hasTestTag("tour")); val card = rule.onNodeWithTag("tour", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
                println("TOUR $n: ${listOf(card.left, card.top, card.width, card.height).map { (it / u).toInt() }}")
                if (card.left < 0f || card.top < 0f || card.right > screen.right || card.bottom > floor + 1) bad += "$n isn't on the screen: $card"
                val item = t.items(1f).map { it.first }; assertEquals(n, if (i == 0) 0 else 1, item.size)
                for (r in item) { if (r.overlaps(card)) bad += "$n covers what it speaks of: $card over $r"; if (r.top < 56 * u - 1 || r.bottom > floor + 1) bad += "$n: what it speaks of isn't on the screen: $r" }
                val buttons = listOf("back", "skip", "next").filter { t.exists(it) }.map { t.focus.places[it]!! }; for (b in buttons) if (b.left < card.left || b.right > card.right || b.bottom > card.bottom || b.height < 44 * u - 1.5f) bad += "$n: a button isn't whole: $b in $card"; buttons.zipWithNext { a, b -> if (b.left < a.right) bad += "$n: buttons overlap" }
                rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult) and inside, useUnmergedTree = true).fetchSemanticsNodes().also { assertTrue(n, it.size >= 4) }.forEach { x -> val l = ArrayList<TextLayoutResult>(); x.config[SemanticsActions.GetTextLayoutResult].action!!(l); l.firstOrNull()?.let { if (it.size.height < it.multiParagraph.height - 1.5f || it.isLineEllipsized(it.lineCount - 1)) bad += "$n: “${it.layoutInput.text}” is cut off" } }
                press(Btn.A) }
            assertTrue("the tour is over", app.overlays.isEmpty()) }
        assertTrue(bad.joinToString("\n"), bad.isEmpty()) }
    @Test fun theTourOnAHandheld() = tour()
    @Test @Config(qualifiers = SQUARE) fun theTourOnFourToThree() = tour()
    @Test @Config(qualifiers = "w640dp-h480dp-land-mdpi") fun theTourOnASmallFourToThree() = tour()
    @Test @Config(qualifiers = EVEN) fun theTourOnASquareScreen() = tour()
    @Test @Config(qualifiers = SMALL) fun theTourOnTheSmallestScreen() = tour()
    @Test @Config(qualifiers = PHONE) fun theTourOnAPhone() = tour()
    @Test @Config(qualifiers = PHONE_SIDE) fun theTourOnAPhoneHeldSideways() = tour()
    @Test @Config(qualifiers = SMALL_PHONE) fun theTourOnASmallPhone() = tour()

    /** The hint "A" under a window presses only what has the focus in that window, also when a finger opened it. Nothing behind it is ever pressed. */
    private fun hintA() { open({ it.copy(controller = 1) }); device.inst = false; var pressed = 0
        for ((n, make) in windows(app).filter { it.first != "CombinationWindow, set" && it.first != "CombinationWindow, remove" && it.first != "LearnWindow" }) { on { it.goHome(); it.change { s -> s.copy(theme = "Dark") }; it.open(SettingsPage(it, 3)) }; val page = app.top!!; assertEquals("behind it A would choose Light", "theme:0", at); lateinit var w: Window; on { it.touch { w = make(); it.show(w) } }; assertTrue(app.touched)
            val hint = w.hints.first { it.btn == Btn.A }.word; val r = rule.onAllNodes(hasContentDescription("A, $hint"), useUnmergedTree = true).fetchSemanticsNodes().single { it.layoutInfo.isPlaced }.boundsInRoot
            assertTrue("$n: the focus shows", w.focus.at in w.focus.places); rule.onRoot().performTouchInput { down(r.center); up() }; settle(600); pressed++; assertTrue("$n: it was pressed", app.top !== w); assertEquals("$n: nothing behind it", "Dark", app.s.theme); assertTrue(app.screen === page); assertEquals("theme:0", page.focus.at)
            on { it.closeAll() }; assertTrue("$n: and the focus shows again", page.lit(page.focus.at) && page.focus.at in page.focus.places) }
        assertTrue("$pressed", pressed >= 6) }
    @Test fun theHintAStaysInItsWindow() = hintA()
    @Test @Config(qualifiers = PHONE) fun theHintAStaysInItsWindowOnAPhone() = hintA()

    // ---- every row of the settings ----
    @Test fun everyRowCanBeReached() { device.hearth = true; keeper.combination.save(List(4) { Place.UP }); make(); app.link.take(hearth); app.start(); show { Root(app) }; for (p in 0..5) { on { it.goHome(); it.open(SettingsPage(it, p)) }; val s = app.screen as SettingsPage; val seen = HashSet<String>(); repeat(26) { seen += at.replace(Regex("acc:\\d+"), "accent"); assertTrue("page $p: $at isn't drawn", at in s.focus.places); val r = s.focus.places[at]!!; settle(200); assertTrue("page $p: $at is out of sight", s.focus.places[at]!!.top >= 56 * u - 1 && s.focus.places[at]!!.bottom <= 720 - 56 * u + 1 || r.height == 0f); press(Btn.DOWN) }; assertEquals("page $p", app.settingsPages()[p].rows.map { it.id }.toSet(), seen) } }
    @Test fun leftAndRightThroughTheCards() { open(); assertEquals("card:0", at); press(Btn.RIGHT); assertEquals("card:1", at); press(Btn.DOWN); assertEquals("card:4", at); press(Btn.LEFT); assertEquals("card:3", at); press(Btn.UP); assertEquals("card:0", at); press(Btn.B); assertTrue("B leaves the first page", device.left) }

    // ---- "About this setting" ----
    @Test @Config(qualifiers = SMALL) fun everyAboutFits() { var rows by mutableStateOf<List<SetRow>?>(null); val high = HashMap<Int, Int>(); device.hearth = true; make(); val l = ArrayList<SetRow>(); fun take() { app.settingsPages().forEach { p -> l += p.rows } }; take(); app.link.take(hearth); app.change { it.copy(matchHearth = true, hearthButtons = true) }; keeper.combination.save(List(4) { Place.UP }); app.combinationChanged(); take(); app.change { it.copy(wallpaper = "x") }; take(); app.link.take(hearth.copy(blur = 7)); take(); app.change { it.copy(matchHearth = false) }; take(); app.change { it.copy(lastArt = true) }; take(); app.change { it.copy(wallpaper = "") }; take(); assertTrue(listOf("art", "image", "noimage", "blur", "none", "set", "change", "drop").all { id -> l.any { it.id == id } }); app.start(); app.open(SettingsPage(app, 0))
        rule.setContent { val r = rows; if (r == null) Root(app) else CompositionLocalProvider(LocalDensity provides Density(u, 1f), LocalFireSerif provides Serif, LocalApp provides app) { Column(Modifier.verticalScroll(rememberScrollState())) { r.forEachIndexed { i, x -> Box(Modifier.onSizeChanged { high[i] = it.height }) { About(x, app) } } } } }; settle()
        val panel = rule.onNodeWithTag("about", useUnmergedTree = true).fetchSemanticsNode().size; val room = panel.height; assertTrue(room > 100); assertEquals("244 wide, as in every app", 244f, panel.width / u, 0.7f); rule.runOnUiThread { rows = l }; settle(); val bad = l.mapIndexedNotNull { i, r -> if (r.about.length > 170) "${r.id}: ${r.about.length} characters" else if (high[i]!! > room) "${r.id}: ${high[i]} high, room for $room" else null }.distinct(); assertTrue(bad.joinToString("\n"), bad.isEmpty()) }

    // ---- Android's font size ----
    /** Roost doesn't follow it: with the largest letters every picture stays the same, point for point. */
    private fun letters() { RuntimeEnvironment.setFontScale(1f); device.hearth = true; keeper.combination.save(List(4) { Place.UP }); make { it.copy(setupDone = false, tourDone = false, controller = 1) }; app.link.take(hearth); app.start(); var size by mutableStateOf(1f); var locked by mutableStateOf(false); val m = LockModel(PlayLock(keeper.combination), keeper.combination, game(), null, NoPlay.GAME_OPEN)
        show { val d = LocalDensity.current; CompositionLocalProvider(LocalDensity provides Density(d.density, size)) { if (locked) LockScreen(app, m, { 0 }) else Root(app) } }; val seen = HashSet<Int>()
        fun same(what: String) { val l = listOf(1f, 2f).map { x -> rule.runOnUiThread { size = x }; settle(600); val f = File(dir, "letters.png"); rule.onRoot().captureRoboImage(f); val b = android.graphics.BitmapFactory.decodeFile(f.path); IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) } }; assertTrue("$what: larger letters change it", l[0].contentEquals(l[1])); assertTrue("$what: a picture of its own", seen.add(l[0].contentHashCode())) }
        same("the setup"); on { it.show(LearnWindow(it)) }; same("the window for the confirm button"); on { it.learning = null; it.closeAll(); it.change { s -> s.copy(setupDone = true) }; it.goHome(); it.stack.removeAll { s -> s is SetupScreen } }; same("the cards"); on { it.startTour() }; same("the tour"); on { it.closeAll() }
        for (p in 0..5) { on { it.goHome(); it.open(SettingsPage(it, p)) }; same("page $p") }; on { it.show(it.pinQuestion()) }; same("a window"); on { it.closeAll(); locked = true }; same("the lockscreen") }
    @Test fun largeLettersChangeNothing() = letters()
    @Test @Config(qualifiers = PHONE) fun largeLettersChangeNothingOnAPhone() = letters()

    // ---- the rules ----
    @Test fun everyListHasItsFade() { val scroll = Regex("""\.(verticalScroll|horizontalScroll|scrollable)\(|\b(LazyColumn|LazyRow|LazyVerticalGrid)\("""); val fade = Regex("""\.(fireListFade|fireSideFade|fireEdgeFade|fireBarFade)\("""); val bad = sources.flatMap { f -> f.readLines().mapIndexedNotNull { i, l -> if (scroll.findAll(l).count() > fade.findAll(l).count()) "${f.name}:${i + 1}" else null } }; assertTrue(bad.joinToString("\n"), bad.isEmpty()) }
    /** Every size of text and every colour comes from the kit. */
    @Test fun nothingOfItsOwn() { val bad = sources.flatMap { f -> f.readLines().mapIndexedNotNull { i, l -> if (Regex("""\b[0-9.]+f?\.sp\b|Color\(0x""").containsMatchIn(l)) "${f.name}:${i + 1} $l" else null } }; assertTrue(bad.joinToString("\n"), bad.isEmpty()); assertFalse("the kit has them now", File("src/main/kotlin/app/hearth/roost/ui/roost").exists())
        assertTrue("never blurred while it is drawn", sources.none { ".blur(" in it.readText() }); assertEquals("Hearth's logo only stands for Hearth", 1, sources.sumOf { Regex("""FireApp\.(Hearth|Cauldron|Ember|Wildfire|Skewer|Woodpile)""").findAll(it.readText()).count() }) }
}
