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
import app.hearth.roost.ui.roost.*
import org.junit.Assert.*
import org.junit.Test
import org.robolectric.annotation.Config
import java.io.File

/** Nothing is cut off, nothing touches, everything can be reached. */
class FitTest : Shots() {
    private val sources = File("src/main/kotlin").walk().filter { it.extension == "kt" }.toList()
    private fun SemanticsNodeInteraction.text(): TextLayoutResult { val r = ArrayList<TextLayoutResult>(); fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(r); return r.first() }

    /** Every minute of twelve hours, beside the card: its lines as wide as the letters really are, and clear of card, header and bar. */
    private fun clock(words: Boolean) { make { it.copy(words = words) }; var t by mutableStateOf(NOW); val m = LockModel(PlayLock(keeper.combination), keeper.combination, game("The Legend of the Lantern Valley and the Long Way Home"), null, true); val cal = java.util.Calendar.getInstance()
        rule.setContent { CompositionLocalProvider(LocalClock provides ("10:47 PM" to 100), LocalNow provides t) { LockScreen(app, m, { 0 }, still = null) } }; settle()
        val card = rule.onNodeWithTag("card", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot; val screen = rule.onRoot().fetchSemanticsNode().boundsInRoot; assertTrue("the card is there", card.right <= screen.right - 27 * u); var widest = 0f; var highest = 0f
        for (h in 0..11) for (min in 0..59 step if (words) 1 else 5) { if (words && min % 5 !in setOf(0, 1, 4)) continue; cal.timeInMillis = NOW; cal.set(java.util.Calendar.HOUR_OF_DAY, h + 12); cal.set(java.util.Calendar.MINUTE, min); rule.runOnUiThread { t = cal.timeInMillis }; rule.waitForIdle()
            val n = rule.onNodeWithTag("clock", useUnmergedTree = true); val b = n.fetchSemanticsNode().boundsInRoot; val l = n.text(); val say = l.layoutInput.text.text; val wide = (0 until l.lineCount).maxOf { l.getLineRight(it) }; widest = maxOf(widest, wide); highest = maxOf(highest, b.height)
            assertTrue("$say is cut off: $wide in ${b.width}", wide <= b.width + 1); assertEquals(say, if (words) say.lines().size else 1, l.lineCount); assertTrue("$say touches the card: ${b.left + wide} of ${card.left}", b.left + wide <= card.left - 12 * u)
            val day = rule.onNodeWithTag("day", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot; assertTrue("$say reaches the header", day.top >= 56 * u); assertTrue("$say reaches the bar", b.bottom <= screen.bottom - 56 * u); assertTrue(day.bottom <= b.top + 1) }
        println("CLOCK words=$words widest ${widest / u} of ${(card.left / u) - 28}, highest ${highest / u}") }
    @Test fun everyTimeInWordsBesideTheCard() = clock(true)
    @Test fun everyTimeInNumbersBesideTheCard() = clock(false)
    @Test @Config(qualifiers = "w960dp-h540dp-land-mdpi") fun everyTimeOnTheG2() = clock(true)

    // ---- the ring ----
    @Test fun theRingIsAsDecided() { assertEquals(52f, RoostHoldSpec.RING.value); assertEquals(3f, RoostHoldSpec.THICK.value); assertEquals(900f, LockModel.FULL_MS); assertEquals(300f, LockModel.EMPTY_MS); assertEquals(72f, RoostClockSpec.WORDS.value); assertEquals(140f, RoostClockSpec.NUMBERS.value) }
    /** A finger on the hint holds it as the button does. */
    @Test fun aFingerOnTheHint() { make(); val w = PlayLock(keeper.combination); val m = LockModel(w, keeper.combination, null, null, false); w.time += 100; show { LockScreen(app, m, { w.time }) }; /* the bar measures its hints once beforehand, without placing them: the one on the screen counts */ val all = rule.onAllNodes(hasContentDescription("A, Hold to unlock"), useUnmergedTree = true); val nodes = all.fetchSemanticsNodes(); val hint = all[nodes.indexOfFirst { it.layoutInfo.isPlaced }]
        rule.mainClock.autoAdvance = false; hint.performTouchInput { down(center) }; settle(500); assertTrue("${m.share}", m.share in 0.3f..0.9f); hint.performTouchInput { up() }; settle(600); assertEquals(0f, m.share); hint.performTouchInput { down(center) }; settle(1200); assertEquals(LockModel.Phase.DONE, m.phase); assertEquals(1, w.free); hint.performTouchInput { up() }; settle(100); assertEquals(1, w.left) }

    /** The hints change while the screen is there: to the combination, back, and to the open lockscreen. */
    @Test fun theHintsChangeWhileItShows() { val mine = List(4) { Place.UP }; keeper.combination.save(mine); make(); val w = PlayLock(keeper.combination); val m = LockModel(w, keeper.combination, game(), null, true); w.time += 100; rule.mainClock.autoAdvance = false; show { LockScreen(app, m, { w.time }) }
        fun hold(p: Place, b: Btn) { rule.runOnUiThread { w.time += 10; m.press(p, b, w.time) }; settle(1200); rule.runOnUiThread { m.release(p) }; settle(100) }
        hold(Place.SOUTH, Btn.A); assertEquals(LockModel.Phase.COMBINATION, m.phase); rule.onAllNodes(hasContentDescription("B, Hold to start over"), useUnmergedTree = true).onFirst().assertExists(); hold(Place.EAST, Btn.B); assertEquals(LockModel.Phase.REST, m.phase); rule.onAllNodes(hasContentDescription("X, Hold to play"), useUnmergedTree = true).onFirst().assertExists(); hold(Place.SOUTH, Btn.A); rule.runOnUiThread { mine.forEach { w.time += 10; m.press(it, null, w.time); m.release(it) } }; settle(300); assertEquals(1, w.left) }

    // ---- every window ----
    private val json = """[{"tag_name":"v0.10.10","body":"**Small things.** Read this first.\n\n- The lockscreen comes up faster when the screen goes off and on again.\n- The settings say how long the combination is.\n- Two small fixes.\n- And more.","assets":[{"name":"Roost-0.10.10.apk","browser_download_url":"https://x/a.apk"},{"name":"Roost-0.10.10.apk.sha256","browser_download_url":"https://x/a.apk.sha256"}]}]"""
    private fun windows(a: App): List<Pair<String, () -> Window>> = listOf("Question" to { a.pinQuestion() }, "Choose, time" to { Choose(a, "Time", listOf("Words", "Numbers"), 0, listOf("“Just past quarter to ten”", "“21:47”")) {} }, "Choose, theme" to { Choose(a, "Theme", THEMES, 1) {} }, "UpdateQuestion" to { UpdateQuestion(a) }, "ChangesWindow" to { ChangesWindow(a, a.changesText()!!) }, "CrashScreen" to { CrashScreen(a, "x") }, "LearnWindow" to { LearnWindow(a) }, "SliderWindow" to { SliderWindow(a, "Sound volume", 60) {} }, "LicenceWindow" to { LicenceWindow(a, a.licences().filter { it.text.length > 1500 }.minBy { it.text.length }) }, "CombinationWindow, set" to { CombinationWindow(a, CombinationWindow.Job.SET) }, "CombinationWindow, remove" to { CombinationWindow(a, CombinationWindow.Job.REMOVE) })
    private fun fit(controller: Int) { keeper.combination.save(List(8) { Place.UP }); open({ it.copy(controller = controller) }); on { it.updates.fetch = { json }; it.updates.check(true) }; on { it.closeAll() }; val bad = ArrayList<String>(); val screen = rule.onRoot().fetchSemanticsNode().boundsInRoot; val all = windows(app); val row = Regex("[cl]:\\d+|bar")
        for ((n, make) in all) { lateinit var w: Window; on { w = make(); it.show(w) }; val floor = screen.bottom - if (app.showsHints) 56 * u else 0f
            fun look(at: String) { val p = w.focus.places; p.filterKeys { !row.matches(it) }.forEach { (id, r) -> if (r.height < 44 * u - 1.5f) bad += "$n, $at: the button $id is ${r.height / u} high"; if (r.top < screen.top || r.bottom > floor + 1 || r.left < screen.left || r.right > screen.right) bad += "$n, $at: $id isn't on the screen" }
                if (w !is CombinationWindow) { val lit = p[w.focus.at]; if (lit == null) bad += "$n, $at: the focus is on ${w.focus.at}, which isn't there" else if (lit.top < screen.top - 1 || lit.bottom > floor + 1) bad += "$n, $at: ${w.focus.at} has the focus and isn't on the screen" } }
            look("opened"); rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes().forEach { t -> val r = ArrayList<TextLayoutResult>(); t.config[SemanticsActions.GetTextLayoutResult].action!!(r); r.firstOrNull()?.let { if (it.size.height < it.multiParagraph.height - 1.5f) bad += "$n: “${it.layoutInput.text}” is cut off" } }
            repeat(8) { press(Btn.DOWN); look("down $it") }; repeat(8) { press(Btn.UP); look("up $it") }; on { it.learning = null; it.entering = null; it.closeAll() } }
        assertTrue(bad.distinct().take(30).joinToString("\n"), bad.isEmpty())
        val known = all.map { it.first.substringBefore(',') }.toSet(); assertEquals("a new window has to be added above", sources.flatMap { f -> Regex("""class (\w+)\(.*\) : Window\(app""").findAll(f.readText()).map { it.groupValues[1] } }.toSet(), known) }
    @Test @Config(qualifiers = SMALL) fun everyWindowOnTheSmallestScreen() = fit(1)
    @Test @Config(qualifiers = SMALL_PHONE) fun everyWindowOnASmallPhone() = fit(0)

    // ---- every row of the settings ----
    @Test fun everyRowCanBeReached() { device.hearth = true; keeper.combination.save(List(4) { Place.UP }); make(); app.link.take(hearth); app.start(); show { Root(app) }; for (p in 0..5) { on { it.goHome(); it.open(SettingsPage(it, p)) }; val s = app.screen as SettingsPage; val seen = HashSet<String>(); repeat(26) { seen += at.replace(Regex("acc:\\d+"), "accent"); assertTrue("page $p: $at isn't drawn", at in s.focus.places); val r = s.focus.places[at]!!; settle(200); assertTrue("page $p: $at is out of sight", s.focus.places[at]!!.top >= 56 * u - 1 && s.focus.places[at]!!.bottom <= 720 - 56 * u + 1 || r.height == 0f); press(Btn.DOWN) }; assertEquals("page $p", app.settingsPages()[p].rows.map { it.id }.toSet(), seen) } }
    @Test fun leftAndRightThroughTheCards() { open(); assertEquals("card:0", at); press(Btn.RIGHT); assertEquals("card:1", at); press(Btn.DOWN); assertEquals("card:4", at); press(Btn.LEFT); assertEquals("card:3", at); press(Btn.UP); assertEquals("card:0", at); press(Btn.B); assertTrue("B leaves the first page", device.left) }

    // ---- "About this setting" ----
    @Test @Config(qualifiers = SMALL) fun everyAboutFits() { var rows by mutableStateOf<List<SetRow>?>(null); val high = HashMap<Int, Int>(); device.hearth = true; make(); val l = ArrayList<SetRow>(); fun take() { app.settingsPages().forEach { p -> l += p.rows } }; take(); app.link.take(hearth); app.change { it.copy(matchHearth = true, hearthButtons = true) }; keeper.combination.save(List(4) { Place.UP }); app.combinationChanged(); take(); app.start(); app.open(SettingsPage(app, 0))
        rule.setContent { val r = rows; if (r == null) Root(app) else CompositionLocalProvider(LocalDensity provides Density(u, 1f), LocalFireSerif provides Serif, LocalApp provides app) { Column(Modifier.verticalScroll(rememberScrollState())) { r.forEachIndexed { i, x -> Box(Modifier.onSizeChanged { high[i] = it.height }) { About(x, app) } } } } }; settle()
        val room = rule.onNodeWithTag("about", useUnmergedTree = true).fetchSemanticsNode().size.height; assertTrue(room > 100); rule.runOnUiThread { rows = l }; settle(); val bad = l.mapIndexedNotNull { i, r -> if (r.about.length > 170) "${r.id}: ${r.about.length} characters" else if (high[i]!! > room) "${r.id}: ${high[i]} high, room for $room" else null }.distinct(); assertTrue(bad.joinToString("\n"), bad.isEmpty()) }

    // ---- the rules ----
    @Test fun everyListHasItsFade() { val scroll = Regex("""\.(verticalScroll|horizontalScroll|scrollable)\(|\b(LazyColumn|LazyRow|LazyVerticalGrid)\("""); val fade = Regex("""\.(fireListFade|fireSideFade|fireEdgeFade)\("""); val bad = sources.flatMap { f -> f.readLines().mapIndexedNotNull { i, l -> if (scroll.findAll(l).count() > fade.findAll(l).count()) "${f.name}:${i + 1}" else null } }; assertTrue(bad.joinToString("\n"), bad.isEmpty()) }
    /** Sizes of text and colours come from the kit; Roost's own stand in ui/roost, each file marked for kit 38. */
    @Test fun nothingOfItsOwnOutsideRoost() { val own = sources.filter { "/ui/roost/" !in it.path }; val bad = own.flatMap { f -> f.readLines().mapIndexedNotNull { i, l -> if (Regex("""\b[0-9.]+f?\.sp\b|Color\(0x""").containsMatchIn(l) && "0xFF2A1B06" !in l) "${f.name}:${i + 1} $l" else null } }; assertTrue(bad.joinToString("\n"), bad.isEmpty()); val mine = sources - own.toSet(); assertTrue(mine.size >= 5); assertTrue(mine.all { "// moves to kit 38" in it.readText() })
        assertTrue("never blurred while it is drawn", sources.none { ".blur(" in it.readText() }); assertTrue("no other app's logo stands for Roost", sources.none { Regex("""FireMark\(|FireBrand\(|FireDimMark\(""").containsMatchIn(it.readText()) }) }
}
