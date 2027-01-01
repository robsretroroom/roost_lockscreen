package app.hearth.roost

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import app.hearth.roost.LockModel.Phase
import app.hearth.roost.firelight.*
import app.hearth.roost.guard.Place
import app.hearth.roost.ui.*
import org.junit.Assert.*
import org.junit.Test
import org.robolectric.annotation.Config
import java.io.File
import java.io.InputStream

/** What Paul asked for on 1 January 2027: a value's window, the tour and a finger, updates, permissions, and every way to unlock. */
class Rc10Test : Shots() {
    private fun tap(x: Float, y: Float) { rule.onRoot().performTouchInput { down(Offset(x, y)); up() }; settle(600) }
    private fun tap(r: androidx.compose.ui.geometry.Rect) = tap(r.center.x, r.center.y)
    private fun texts(t: String) = rule.onAllNodes(hasText(t), useUnmergedTree = true).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced }
    private fun node(d: String) = rule.onAllNodes(hasContentDescription(d), useUnmergedTree = true).fetchSemanticsNodes().first { it.layoutInfo.isPlaced }.boundsInRoot
    private val screen get() = rule.onRoot().fetchSemanticsNode().boundsInRoot

    // ---- a value ----
    private fun value(pad: Int) { open({ it.copy(controller = pad, soundVolume = 60) }); val set = ArrayList<Int>(); lateinit var w: SliderWindow
        fun show() = on { w = SliderWindow(it, "Sound volume", 60) { v -> set += v }; it.show(w) }
        show(); assertEquals("the focus starts on the bar", "bar", at); assertEquals(listOf("Change", "Done", "Cancel"), w.hints.map { it.word }); press(Btn.RIGHT, Btn.RIGHT, Btn.LEFT); assertEquals(listOf(65, 70, 65), set); press(Btn.A); assertTrue("A is Done", app.overlays.isEmpty()); assertEquals("and keeps it", 65, set.last())
        for (away in listOf("B", "Cancel", "beside it")) { set.clear(); show(); press(Btn.LEFT); assertEquals(listOf(55), set); sounds.heard.clear(); when (away) { "B" -> press(Btn.B); "Cancel" -> tap(w.focus.places["no"]!!); else -> tap(4f, screen.height / 2) }; assertTrue(away, app.overlays.isEmpty()); assertEquals("$away brings the old value back", 60, set.last()); assertEquals(listOf(FireSound.Back), sounds.heard) }
        set.clear(); show(); press(Btn.DOWN); assertEquals(listOf("Select", "Cancel"), w.hints.map { it.word }); assertTrue(at == "no" || at == "ok")
        // a finger: the number and the setting follow it, and one sound when it lets go
        val b = w.focus.places["bar"]!!; sounds.heard.clear(); rule.onRoot().performTouchInput { down(Offset(b.left + b.width * .2f, b.center.y)) }; for (i in 3..6) { rule.onRoot().performTouchInput { moveTo(Offset(b.left + b.width * i / 10f, b.center.y)) }; settle(50) }
        assertTrue("it follows: $set", set.size >= 3 && set == set.sorted()); assertEquals(w.v, set.last()); assertEquals("the number too", 1, texts("${w.v}%").size); assertTrue("nothing is heard yet", sounds.heard.isEmpty()); rule.onRoot().performTouchInput { up() }; settle(); assertEquals("one sound", 1, sounds.heard.size); assertTrue("it stays open", app.top === w)
        tap(w.focus.places["ok"]!!); assertTrue(app.overlays.isEmpty()); assertEquals("Done keeps it", w.v, set.last()) }
    @Test fun aValue() = value(1)
    @Test @Config(qualifiers = PHONE) fun aValueByTouchOnAPhone() = value(2)
    @Test fun theVolumeIsHeardAtOnce() { open({ it.copy(soundVolume = 60) }); val row = app.settingsPages()[3].rows.first { it.id == "volume" }; on { row.press() }; press(Btn.RIGHT); assertEquals(0.65f, FireSounds.volume); press(Btn.B); assertEquals(0.60f, FireSounds.volume); assertEquals(60, app.s.soundVolume) }

    // ---- the tour and a finger ----
    private fun behind(pad: Int) { open({ it.copy(tourDone = false, controller = pad) }); val s = app.s
        for (i in 0..4) { settle(600); val t = app.top as Tour; assertEquals(i, t.step); val card = rule.onNodeWithTag("tour", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot; val cards = app.screen!!.focus.places.filterKeys { it.startsWith("card:") }.values.toList()
            val points = t.items(1f).map { it.first.center } + cards.map { it.center } + listOf(Offset(4f, 4f), Offset(screen.width - 4, screen.height / 2), Offset(screen.width / 2, screen.height / 2)); var n = 0
            for (p in points) if (!card.contains(p) && p.y < screen.height - 60 * u && p.y > 0) { n++; val was = app.screen!!.focus.at; tap(p.x, p.y); assertTrue("card ${i + 1}: a tap at $p", app.top === t && t.step == i && app.stack.size == 1); assertEquals(was, app.screen!!.focus.at) }
            assertTrue("card ${i + 1}: $n", n >= 2); tap(t.focus.places["next"]!!); if (i in 1..3) { tap((app.top as Tour).focus.places["back"]!!); assertEquals("Back works by finger", i, (app.top as Tour).step); tap(app.top!!.focus.places["next"]!!) } }
        assertTrue("Finish works by finger", app.overlays.isEmpty()); assertEquals(s.copy(tourDone = true), app.s); assertEquals(1, app.stack.size)
        if (app.showsHints) { on { it.startTour() }; tap(node("A, Next")); assertEquals("the hint A", 1, (app.top as Tour).step); tap(node("B, Back")); assertEquals("the hint B", 0, (app.top as Tour).step); tap(node("Start, Skip tour")); assertTrue("the hint Start", app.overlays.isEmpty()) }
        else { on { it.startTour() }; tap(app.top!!.focus.places["skip"]!!); assertTrue("Skip tour", app.overlays.isEmpty()) } }
    @Test fun nothingBehindTheTour() = behind(1)
    @Test @Config(qualifiers = SQUARE) fun nothingBehindTheTourOnFourToThree() = behind(1)
    @Test @Config(qualifiers = EVEN) fun nothingBehindTheTourOnASquareScreenByTouch() = behind(2)
    @Test @Config(qualifiers = PHONE) fun nothingBehindTheTourOnAPhone() = behind(2)
    /** Card 2 on 4:3 and square: 400 wide and below its item, as card 3. */
    private fun cardTwo() { open({ it.copy(tourDone = false, controller = 1) }); for (i in 1..2) { press(Btn.A); settle(600); val t = app.top as Tour; val c = rule.onNodeWithTag("tour", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot; assertEquals("card ${i + 1}", 400f, c.width / u, 1.5f); assertTrue("below its item", c.top >= t.items(1f).single().first.bottom) } }
    @Test @Config(qualifiers = SQUARE) fun cardTwoOnFourToThree() = cardTwo()
    @Test @Config(qualifiers = EVEN) fun cardTwoOnASquareScreen() = cardTwo()

    // ---- the sounds of what leads back ----
    @Test fun whatLeadsBackSoundsLikeIt() { open({ it.copy(controller = 1) }); fun back(what: String, f: () -> Unit) { sounds.heard.clear(); f(); assertEquals(what, listOf(FireSound.Back), sounds.heard) }
        on { it.show(it.pinQuestion()) }; on { it.top!!.focus.at = "b:0" }; back("Not now") { press(Btn.A) }; on { it.show(AboutWindow(it)) }; back("Close") { press(Btn.A) }; on { it.show(ChangesWindow(it, it.changesText()!!)) }; back("Close") { press(Btn.A) }; on { it.show(UpdateQuestion(it)) }; on { it.top!!.focus.at = "no" }; back("Later") { press(Btn.A) }
        on { it.show(CombinationWindow(it, CombinationWindow.Job.SET)) }; back("Cancel of the combination") { tap(texts("Cancel").single().boundsInRoot) }; assertNull(app.entering); on { it.show(LearnWindow(it)) }; back("Cancel of the confirm button") { tap(texts("Cancel").single().boundsInRoot) }; on { it.show(LearnWindow(it)) }; back("Start cancels too") { press(Btn.START) }; assertNull(app.learning); assertTrue(app.overlays.isEmpty())
        on { it.startTour() }; back("Start skips the tour") { press(Btn.START) }; assertTrue(app.overlays.isEmpty()) }
    @Test @Config(qualifiers = PHONE) fun skipTourSoundsLikeIt() { open({ it.copy(tourDone = false, controller = 2) }); sounds.heard.clear(); tap(app.top!!.focus.places["skip"]!!); assertEquals(listOf(FireSound.Back), sounds.heard) }

    // ---- looks ----
    /** No button of a window, of the tour's card or of a tip has the glass look: every one says its look, and glass is only for pages. The kit's own windows have a test in the kit. */
    @Test fun noGlassOnAWindow() { val bad = ArrayList<String>(); val files = File("src/main/kotlin/app/hearth/roost/ui").listFiles()!!.filter { it.extension == "kt" }; val windows = HashSet<String>()
        for (f in files) { var of = ""; f.readLines().forEachIndexed { i, l -> Regex("""^(?:abstract |open )?class (\w+)\(.*""").find(l)?.let { of = it.groupValues[1]; if (Regex("""\) : Window\(""").containsMatchIn(l)) windows += of }
            val n = Regex("""\b(Pill|FireButton)\((?!layer: Layer)""").findAll(l).count(); val own = Regex("""FireButtonStyle\.(Quiet|Accent|Danger)|, style, icon""").findAll(l).count(); val glass = "FireButtonStyle.Glass" in l
            if (glass && of != "CrashScreen") bad += "${f.name}:${i + 1} glass in $of"; if (n > 0 && of != "CrashScreen" && own == 0) bad += "${f.name}:${i + 1} a button that doesn't say its look" } }
        assertTrue(bad.joinToString("\n"), bad.isEmpty()); assertTrue("$windows", windows.containsAll(listOf("Question", "Choose", "UpdateQuestion", "ChangesWindow", "SliderWindow", "AboutWindow", "LearnWindow", "CombinationWindow"))) }
    /** One button, one hint, with the word that stands on it. */
    @Test fun oneButtonOneHint() { open({ it.copy(controller = 1) }); for (w in listOf(AboutWindow(app), ChangesWindow(app, app.changesText()!!))) { on { it.show(w) }; assertEquals(listOf(Hint(Btn.A, "Close")), w.hints); on { it.closeAll() } } }
    /** Every message fits: on one line where there is room, on two on the narrowest phone. */
    private fun messages() { open({ it.copy(controller = 1) }); val all = File("src/main/kotlin/app/hearth/roost/ui").listFiles()!!.flatMap { f -> Regex("""\bsay\((?:if \([^"]*\) )?"([^"]+)"(?: else "([^"]+)")?""").findAll(f.readText()).flatMap { m -> m.groupValues.drop(1).filter { it.isNotEmpty() } } }.map { it.replace("\${x.version}", "0.3.0-rc10") } + fireStillDownloading(.52f); assertTrue("${all.size}", all.size >= 20); val bad = ArrayList<String>()
        for (t in all.distinct()) { on { it.say(t, false) }; val n = texts(t).single(); val l = ArrayList<TextLayoutResult>(); n.config[SemanticsActions.GetTextLayoutResult].action!!(l); if (l[0].isLineEllipsized(l[0].lineCount - 1)) bad += t; if (l[0].lineCount > 1 && !app.narrow) bad += "two lines: $t"; val floor = screen.bottom - 56 * u; if (kotlin.math.abs(floor - n.boundsInRoot.bottom - 12 * u) > 16 * u) bad += "not above the bar: $t" }
        assertTrue(bad.joinToString("\n"), bad.isEmpty()) }
    @Test fun theMessagesFit() = messages()
    @Test @Config(qualifiers = SMALL_PHONE) fun theMessagesFitOnASmallPhone() = messages()
    @Test fun whatSaysWhatToDoStaysLonger() { open(); rule.mainClock.autoAdvance = false; on { it.say("Copied") }; settle(3000); assertNull(app.note); on { it.say("Allow it", false) }; settle(4000); assertNotNull(app.note); settle(1500); assertNull(app.note) }

    // ---- rows ----
    @Test fun whatIsOnlyRead() { open({ it.copy(controller = 1) }); var n = 0; for (p in 0..2) for (r in app.settingsPages()[p].rows.filter { it.read }) { n++; on { it.goHome(); it.open(SettingsPage(it, p)); it.top!!.focus.at = r.id }; settle(500); assertTrue("${r.id}: no hint", app.top!!.hints.none { it.btn == Btn.A }); sounds.heard.clear(); press(Btn.A); tap(app.top!!.focus.places[r.id]!!); assertNull(r.id, app.note); assertTrue(app.overlays.isEmpty()); assertTrue(sounds.heard.isEmpty()) }; assertEquals("remove, limits, forgot, home, none", 5, n) }
    @Test fun aFingerOnWhatHearthSets() { device.hearth = true; make { it.copy(matchHearth = true, controller = 1) }; app.link.take(hearth); app.start(); show { Root(app) }; on { it.open(SettingsPage(it, 3)) }; press(Btn.A); assertNull("A does nothing", app.note); tap(app.top!!.focus.places["theme:1"]!!); assertEquals("Hearth sets this. See Settings, Hearth", app.note!!.text); assertNull("it only explains", app.note!!.ok); assertEquals("Dark", app.s.theme) }
    /** Without a controller no new combination can be set, and one that is on can still go. */
    @Test fun aCombinationWithoutAController() { device.pad = false; open({ it.copy(controller = 2) }); fun row(id: String): SetRow { return app.settingsPages()[1].rows.first { it.id == id } }; assertTrue(row("set").locked); assertEquals("Needs a controller", row("set").sub); on { it.open(SettingsPage(it, 1)) }; assertTrue(app.top!!.dead("set")); tap(app.top!!.focus.places["set"]!!); assertTrue(app.overlays.isEmpty())
        on { it.goHome(); it.open(SetupScreen(it)); (it.screen as SetupScreen).press("next"); (it.screen as SetupScreen).press("next") }; val s = app.screen as SetupScreen; assertTrue(s.dead("combination")); assertEquals(1, texts("Needs a controller").size); tap(s.focus.places["combination"]!!); assertTrue(app.overlays.isEmpty())
        keeper.combination.save(List(4) { Place.UP }); on { it.combinationChanged() }; assertFalse("on, it can go in the setup", s.dead("combination")); on { it.goHome(); it.open(SettingsPage(it, 1)) }; assertTrue("another one needs a controller", row("change").locked); assertFalse(row("drop").locked); tap(app.top!!.focus.places["drop"]!!); assertTrue(app.top is Question); assertEquals("the focus on Cancel", "b:0", at); on { it.top!!.back() }; assertTrue(keeper.combination.set); on { it.dropCombination(); it.top!!.press("b:1") }; assertFalse("gone", keeper.combination.set)
        device.pad = true; on { it.combinationChanged() }; assertFalse(row("set").locked); keeper.combination.save(List(4) { Place.UP }); on { it.dropCombination() }; assertTrue("with a controller it is asked for", app.top is CombinationWindow) }
    /** Without Hearth, or with the game switched off, nothing speaks of a last game. */
    @Test fun noGameNoWords() { fun spoken(): List<String> = rule.onAllNodes(SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.Text), useUnmergedTree = true).fetchSemanticsNodes().flatMap { n -> n.config[androidx.compose.ui.semantics.SemanticsProperties.Text].map { it.text } }.filter { "last game" in it }
        open({ it.copy(setupDone = false, tourDone = false, setupStep = 3, controller = 1) }); on { it.askRoot(true); (it.screen as SetupScreen).press("try") }; assertEquals(1, texts("Next time your device wakes, the rooster is there. Hold A to unlock.").size); val s = app.screen as SetupScreen
        on { s.press("back") }; assertTrue(s.dead("game")); assertEquals(1, texts("Needs Hearth").size); val was = app.s; on { it.touch { s.focus.at = "game" } }; press(Btn.A); assertEquals(was, app.s); on { it.change { x -> x.copy(setupDone = true) }; it.goHome(); it.startTour() }; for (i in 0..4) { settle(400); assertEquals("card ${i + 1}", emptyList<String>(), spoken()); press(Btn.A) }
        assertTrue(app.settingsPages()[0].rows.first { it.id == "game" }.let { it.locked && !it.lock && it.sub == "Needs Hearth" }); device.hearth = true; on { it.link.take(hearth) }; assertFalse(app.settingsPages()[0].rows.first { it.id == "game" }.locked); on { it.startTour() }; assertEquals(1, spoken().size); on { it.change { x -> x.copy(lastGame = false) } }; assertEquals(0, spoken().size) }
    @Test fun theClocksExample() { device.clock24 = false; open(); on { it.settingsPages()[0].rows.first { r -> r.id == "clock" }.press() }; assertEquals(1, texts("“9:47”").size); assertEquals(0, texts("“21:47”").size) }
    /** Our own window says why before Android's page opens; the setup has none. */
    @Test fun permissionsSayWhy() { device.over = false; device.notes = false; device.inst = false; keeper.root = false; open({ it.copy(controller = 1) }); on { it.open(SettingsPage(it, 5)) }; fun row(id: String) = app.settingsPages()[5].rows.first { it.id == id }
        for (id in listOf("over", "notes", "install")) { assertEquals("Not allowed", row(id).value); assertEquals("Allow in Android settings", row(id).sub); assertEquals("a coal", false, row(id).ember); on { row(id).press() }; assertTrue(id, app.top is Question); assertFalse(id in device.asked); press(Btn.B); assertFalse(id in device.asked); on { row(id).press() }; press(Btn.A); assertEquals(id, device.asked.last()) }
        on { it.askRoot(false) }; assertEquals("Not allowed", row("root").value); device.over = true; on { it.back() }; assertEquals("Allowed", row("over").value); assertEquals(true, row("over").ember); assertNull(row("over").sub); val fresh = App(device, Store(dir), dir, keeper, kotlinx.coroutines.Dispatchers.Unconfined, sounds = sounds); assertEquals("Not asked yet", fresh.settingsPages()[5].rows.first { it.id == "root" }.value) }

    // ---- updates ----
    private val json = """[{"tag_name":"v0.9.0","body":"- New","assets":[{"name":"Roost-0.9.0.apk","browser_download_url":"https://x/a.apk"},{"name":"Roost-0.9.0.apk.sha256","browser_download_url":"https://x/a.apk.sha256"}]}]"""
    private val apk = ByteArray(200_000) { it.toByte() }; private val sum = java.security.MessageDigest.getInstance("SHA-256").digest(apk).joinToString("") { "%02x".format(it) }; private var loads = 0
    /** GitHub, and what happens while half of it is there. */
    private fun github(half: () -> Unit = {}) { app.updates.fetch = { json }; app.updates.load = { u -> if (u.endsWith("sha256")) sum.byteInputStream() to 64L else { loads++; (object : InputStream() { var at = 0; override fun read() = throw UnsupportedOperationException(); override fun read(b: ByteArray, o: Int, l: Int): Int { if (at == apk.size) return -1; if (at > 0) half(); val n = minOf(l, 104_000, apk.size - at); apk.copyInto(b, o, at, at + n); at += n; return n } }) to apk.size.toLong() } } }
    @Test fun aPressWhileItLoads() { open({ it.copy(controller = 1) }); val said = ArrayList<String>(); github { app.updates.pressed(); app.updates.download(); said += app.note!!.text; assertTrue("no window", app.overlays.isEmpty()) }; on { it.updates.check(true) }; assertTrue("the row says it first", app.overlays.isEmpty()); on { it.updates.download() }; assertEquals("once", 1, loads); assertTrue("$said", said.isNotEmpty() && said.all { Regex("Still downloading, \\d+%").matches(it) }); assertEquals(1, device.installs); assertNull(app.updates.state.download) }
    @Test fun itGoesOnAfterInstallApps() { device.inst = false; open({ it.copy(controller = 1) }); github(); on { it.updates.check(true); it.updates.pressed() }; press(Btn.A); assertTrue("why first", app.top is Question); press(Btn.A); assertEquals(listOf("install"), device.asked); assertEquals(0, loads); device.inst = true; on { it.back() }; assertEquals("by itself", 1, loads); assertEquals(1, device.installs); on { it.back() }; assertEquals("and only once", 1, loads) }
    /** Android may end an app whose permission changes: the new start goes on. */
    @Test fun itGoesOnAfterANewStart() { device.inst = false; open({ it.copy(controller = 1) }); github(); on { it.updates.check(true); it.updates.pressed() }; press(Btn.A, Btn.A); device.inst = true; app = App(device, Store(dir), dir, keeper, kotlinx.coroutines.Dispatchers.Unconfined, sounds = sounds); github(); rule.runOnUiThread { app.start(); app.back() }; settle(); assertEquals(1, loads); assertEquals(1, device.installs) }
    @Test fun itStaysAskedFor() { device.inst = false; open({ it.copy(controller = 1) }); github(); on { it.updates.check(true); it.updates.download() }; press(Btn.A); on { it.back() }; assertEquals(0, loads); assertEquals("Allow Roost to install apps first", app.note!!.text); device.inst = true; on { it.back() }; assertEquals("it was given up", 0, loads) }
    @Test fun anErrorGoesIntoTheLog() { open(); app.updates.fetch = { json }; app.updates.load = { throw java.net.UnknownHostException("github.com") }; on { it.updates.check(true); it.updates.download() }; assertEquals("The download didn’t work. Try again", app.note!!.text); assertTrue(keeper.notes.toString(), keeper.notes.any { "UnknownHost" in it }) }

    // ---- after a crash ----
    private fun crash() { make { it.copy(tourDone = false, controller = 1) }; app.start("java.lang.RuntimeException: x"); show { Root(app) }; assertTrue(app.top is CrashScreen); assertTrue("a page, no window", app.overlays.isEmpty()); assertEquals("go", at); assertEquals(listOf(Hint(Btn.A, "Select"), Hint(Btn.B, "Continue")), app.top!!.hints); on { it.back() }; assertTrue("no tour over it", app.top is CrashScreen); assertEquals("the raw error never shows", 0, rule.onAllNodes(hasText("Exception", substring = true), useUnmergedTree = true).fetchSemanticsNodes().size)
        press(Btn.RIGHT); assertEquals("copy", at); press(Btn.A); assertTrue("Exception" in device.copied); press(Btn.B); assertTrue("then the tour", app.top is Tour) }
    @Test fun afterACrash() = crash()
    @Test @Config(qualifiers = PHONE) fun afterACrashOnAPhone() = crash()

    // ---- every way to unlock ----
    private val mine = listOf(Place.UP, Place.EAST, Place.L1, Place.SOUTH); private val w by lazy { PlayLock(keeper.combination) }; private lateinit var m: LockModel
    private fun lock(combination: Boolean, game: Boolean = true) { if (combination) keeper.combination.save(mine); make(); m = LockModel(w, keeper.combination, if (game) game() else null, null, if (game) null else NoPlay.NO_GAME); w.time += 100; rule.mainClock.autoAdvance = false; show { LockScreen(app, m, { w.time }) } }
    private fun hold(p: Place, b: Btn?, ms: Long = 1200) { rule.runOnUiThread { w.time += 10; m.press(p, b, w.time) }; settle(ms); rule.runOnUiThread { m.release(p) }; settle(100) }
    private fun enter(l: List<Place>) { for (p in l) { rule.runOnUiThread { w.time += 10; m.press(p, if (p == Place.EAST) Btn.B else if (p == Place.SOUTH) Btn.A else null, w.time); m.release(p) }; settle(30) } }
    private fun finger(d: String, dy: Float = 0f, ms: Long = 1200) { val r = node(d); rule.onRoot().performTouchInput { down(Offset(r.center.x, if (dy == 0f) r.center.y else screen.bottom + dy * u)) }; settle(ms); rule.onRoot().performTouchInput { up() }; settle(150) }
    @Test fun heldA() { lock(false); hold(Place.SOUTH, Btn.A, 400); assertEquals("too short", 0, w.free); settle(600); hold(Place.SOUTH, Btn.A); assertEquals(1, w.free); assertEquals(1, w.left) }
    /** Anywhere in the height of the bar, not only on the hint. */
    private fun byFinger() { lock(false, game = false); finger("A, Hold to unlock", -53f); assertEquals("at the bar's upper edge", 1, w.free); assertEquals("and it leaves at once", 1, w.left) }
    @Test fun aFingerInTheWholeHeight() = byFinger()
    @Test @Config(qualifiers = PHONE) fun aFingerInTheWholeHeightOnAPhone() = byFinger()
    @Test @Config(qualifiers = SQUARE) fun aFingerInTheWholeHeightOnFourToThree() = byFinger()
    @Test fun aFingerOnTheHintItself() { lock(false); finger("A, Hold to unlock"); assertEquals(1, w.free); assertEquals(1, w.left) }
    /** While the finger holds, the hints change under it. Afterwards nothing is stuck: a finger can hold again, and unlocking doesn't wait. */
    private fun fingerAndCombination(dy: Float) { lock(true); repeat(3) { n -> finger("A, Hold to unlock", dy); assertEquals("round $n", Phase.COMBINATION, m.phase); assertEquals("nothing entered: it goes back", 1, rule.onAllNodes(hasContentDescription("B, Hold to go back"), useUnmergedTree = true).fetchSemanticsNodes().count { it.layoutInfo.isPlaced }); finger("B, Hold to go back", dy); assertEquals("round $n", Phase.REST, m.phase) }
        finger("A, Hold to unlock", dy); enter(mine.take(2)); finger("B, Hold to start over", dy); assertEquals(Phase.COMBINATION, m.phase); assertEquals("started over", 0, m.entered); assertEquals("still locked", 0, w.free); enter(mine); assertEquals(1, w.free); assertEquals("at once, no finger is left behind", 1, w.left) }
    @Test fun aFingerAndACombination() = fingerAndCombination(0f)
    @Test fun aFingerAndACombinationAtTheBarsEdge() = fingerAndCombination(-53f)
    /** Two fingers, the second on the other hint: one of them lets go, and nothing stays held. */
    @Test fun twoFingers() { lock(false); val a = node("A, Hold to unlock"); val x = node("X, Hold to play"); rule.onRoot().performTouchInput { down(0, a.center) }; settle(200); rule.onRoot().performTouchInput { down(1, x.center) }; settle(100); rule.onRoot().performTouchInput { up(1) }; settle(900); rule.onRoot().performTouchInput { up(0) }; settle(400); assertEquals(0, w.free); assertEquals(0f, m.share); finger("A, Hold to unlock"); assertEquals(1, w.free); assertEquals(1, w.left) }
    @Test fun rightWrongAndLeftWithSelect() { lock(true); hold(Place.SOUTH, Btn.A); enter(listOf(Place.UP, Place.UP, Place.UP, Place.UP)); assertEquals("wrong: still locked", 0, w.free); assertEquals("That was not it", m.note); enter(mine.take(2)); rule.runOnUiThread { m.quit() }; settle(); assertEquals("Select goes back", Phase.REST, m.phase); assertEquals(0, m.entered); assertNull(m.note); assertEquals("and never unlocks", 0, w.free); assertEquals(0, w.left); rule.runOnUiThread { m.quit() }; assertEquals(Phase.REST, m.phase); hold(Place.SOUTH, Btn.A); assertEquals(Phase.COMBINATION, m.phase); enter(mine); assertEquals("right", 1, w.free); assertEquals(1, w.left) }
    @Test fun selectWhileItCompares() { lock(true); w.wait = true; hold(Place.SOUTH, Btn.A); enter(mine); rule.runOnUiThread { m.quit(); w.later!!() }; settle(); assertEquals("the right one counts", 1, w.left) }
    /** Every line of the combination's card can be read, in every shape: also that it was wrong, and what to do when it is forgotten. */
    private fun everyLine(clockStays: Boolean) { for (words in listOf(true, false)) { keeper.combination.save(List(8) { Place.UP }); make { it.copy(words = words) }; m = LockModel(w, keeper.combination, game(), null, null, 6, 581_000); w.time += 100; rule.mainClock.autoAdvance = false
        shown.value = { LockScreen(app, m, { w.time }) }; if (!set) { set = true; show { shown.value() } }; settle(300); hold(Place.SOUTH, Btn.A); assertEquals(Phase.COMBINATION, m.phase); enter(List(8) { Place.DOWN })
        val card = rule.onNodeWithTag("card", useUnmergedTree = true).fetchSemanticsNode(); val c = androidx.compose.ui.geometry.Rect(card.positionInRoot, androidx.compose.ui.geometry.Size(card.size.width.toFloat(), card.size.height.toFloat())); /* what is measured is the card without its margin */ val margin = FireSpec.GAP.value * u; assertTrue("the whole card stands above the bar and below the header", c.bottom + margin <= screen.bottom - 56 * u + 1 && c.top - margin >= 56 * u - 1)
        for (t in listOf("Your combination", "That was not it", "Forgot your combination?")) { val n = texts(t).single(); assertTrue("$t: ${n.size}", n.size.height >= 12 * u); assertTrue("$t stands in the card", n.positionInRoot.y >= c.top - 1 && n.positionInRoot.y + n.size.height <= c.bottom - 12 * u) }
        val last = rule.onAllNodes(hasText("Leave the screen on", substring = true), useUnmergedTree = true).fetchSemanticsNodes().single(); val l = ArrayList<TextLayoutResult>(); last.config[SemanticsActions.GetTextLayoutResult].action!!(l); assertFalse("the last line is whole", l[0].hasVisualOverflow); assertTrue("its height: ${last.size}", last.size.height >= 12 * u); assertTrue("inside the margin: ${last.positionInRoot.y + last.size.height} of ${c.bottom}", last.positionInRoot.y + last.size.height <= c.bottom + 1)
        val clock = rule.onAllNodes(hasTestTag("clock"), useUnmergedTree = true).fetchSemanticsNodes(); assertEquals("the clock", if (clockStays) 1 else 0, clock.size); if (clock.isNotEmpty()) assertFalse("nothing overlaps", clock[0].boundsInRoot.overlaps(c)); if (!clockStays) assertEquals("the exact time stays in the header", 1, rule.onAllNodes(hasText("21:47"), useUnmergedTree = true).fetchSemanticsNodes().size) } }
    private val shown = androidx.compose.runtime.mutableStateOf<@androidx.compose.runtime.Composable () -> Unit>({}); private var set = false
    @Test fun everyLineWide() = everyLine(true)
    @Test @Config(qualifiers = SMALL) fun everyLineSmall() = everyLine(true)
    @Test @Config(qualifiers = SQUARE) fun everyLineOnFourToThree() = everyLine(false)
    @Test @Config(qualifiers = EVEN) fun everyLineOnASquareScreen() = everyLine(false)
    @Test @Config(qualifiers = PHONE) fun everyLineOnAPhone() = everyLine(true)
    @Test @Config(qualifiers = SMALL_PHONE) fun everyLineOnASmallPhone() = everyLine(true)
    @Test @Config(qualifiers = PHONE_SIDE) fun everyLineOnAPhoneSideways() = everyLine(true)
}
