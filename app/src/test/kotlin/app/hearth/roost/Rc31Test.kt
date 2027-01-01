package app.hearth.roost

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.text.TextLayoutResult
import app.hearth.roost.firelight.*
import app.hearth.roost.guard.Place
import app.hearth.roost.ui.*
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.InputStream
import kotlin.coroutines.CoroutineContext

/** The round 0.3.0-rc31: the accent on Light, the chime, the preview of a theme, the words every app shares, and the panel that always fits. */
class Rc31Test : Shots() {
    @After fun silent() { FireAboutFit.cut = null; RuntimeEnvironment.setFontScale(1f) }
    private fun texts(t: String) = rule.onAllNodes(hasText(t), useUnmergedTree = true).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced }
    private val chime = listOf(FireSound.Notify)
    private fun heard(what: String, want: List<FireSound>, f: () -> Unit) { sounds.heard.clear(); f(); settle(); assertEquals(what, want, sounds.heard.toList()) }

    // ---- the accent on Light ----
    private val onLight = listOf(0xB7803A, 0x57A08B, 0x4A78B7, 0x7562B7, 0xB75982, 0xB74B4B, 0xB77335, 0xAE9533, 0x76A03E, 0x3599A6, 0x8F9299, 0xB4510A)
    private fun near(what: String, want: Int, got: Int) { for (s in listOf(16, 8, 0)) assertTrue("$what: %06X, not %06X".format(got and 0xFFFFFF, want), kotlin.math.abs((want shr s and 255) - (got shr s and 255)) <= 1) }
    @Test fun theAccentOnLight() { device.hearth = true; make(); for (i in Accents.names.indices) { val name = Accents.names[i]
        app.change { it.copy(matchHearth = false, theme = "Light", accent = i) }; near(name, onLight[i], app.pal.accent.toArgb()); val own = app.pal.accent
        app.change { it.copy(theme = "Dark") }; near("$name on Dark", Accents.colors[i].toArgb() and 0xFFFFFF, app.pal.accent.toArgb())
        app.change { it.copy(matchHearth = true, accent = 0) }; app.link.take(hearth.copy(theme = "Light", accent = name)); assertEquals("$name by its name from Hearth, once", own, app.pal.accent) } }
    /** What Hearth handed over for the start of a game goes back to it as it came. */
    @Test fun theStartOfAGame() { val p = PendingIntent.getActivity(RuntimeEnvironment.getApplication(), 0, Intent("x").putExtra("accent", 0xB77335), PendingIntent.FLAG_IMMUTABLE); val b = Bundle().apply { putInt("format", 1); putString("title", "x"); putParcelable("play", p) }; assertSame(p, LastGame.read(b) { null }!!.start)
        val send = java.io.File("src/main/kotlin/app/hearth/roost/Locker.kt").readLines().single { "start!!.send(" in it }; assertTrue("nothing of Roost's own goes along: $send", "send(s.activity ?: app, 0, null, null, null, null, " in send) }

    // ---- the chime ----
    private fun json(v: String) = """[{"tag_name":"v$v","body":"- New","assets":[{"name":"Roost-$v.apk","browser_download_url":"https://x/a.apk"},{"name":"Roost-$v.apk.sha256","browser_download_url":"https://x/a.apk.sha256"}]}]"""
    private val apk = ByteArray(1000) { it.toByte() }; private val sum = java.security.MessageDigest.getInstance("SHA-256").digest(apk).joinToString("") { "%02x".format(it) }
    private fun github(v: String = "0.9.0", sha: String = sum, half: () -> Unit = {}) { app.updates.fetch = { json(v) }; app.updates.load = { u -> if (u.endsWith("sha256")) sha.byteInputStream() to 64L else (object : InputStream() { var n = 0; override fun read() = throw UnsupportedOperationException(); override fun read(b: ByteArray, o: Int, l: Int): Int { if (n == apk.size) return -1; if (n > 0) half(); val k = minOf(500, apk.size - n); apk.copyInto(b, o, n, n + k); n += k; return k } }) to apk.size.toLong() } }
    private fun system() { open({ it.copy(controller = 1) }); on { it.open(SettingsPage(it, 5)) }; assertEquals("update", at) }
    @Test fun theAnswerToCheckForUpdates() { system(); app.updates.fetch = { json("0.1.0") }; heard("up to date", chime) { press(Btn.A) }; assertEquals(FireUpdateAnswer.UpToDate, app.updates.state.answer); app.updates.fetch = { throw java.io.IOException() }; heard("no connection", chime) { press(Btn.A) }; assertEquals(FireUpdateAnswer.Unreachable, app.updates.state.answer); github(); heard("found", chime) { press(Btn.A) }; assertEquals("0.9.0", app.updates.state.available); assertNull("the row says it", app.note) }
    @Test fun aDownload() { system(); val during = ArrayList<FireSound>(); github { during += sounds.heard; sounds.heard.clear(); app.sounds.once { app.updates.pressed() }; during += sounds.heard; assertTrue(app.note!!.text.startsWith("Still downloading")) }; on { it.updates.check(true) }
        heard("finished: once", chime) { on { it.updates.download() } }; assertEquals("its start and “Still downloading” are silent", emptyList<FireSound>(), during); assertEquals(1, device.installs)
        github(sha = "0".repeat(64)); heard("it didn't work", chime) { on { it.updates.download() } }; assertEquals("The download was damaged. Try again", app.note!!.text) }
    @Test fun foundByItself() { open(); github(); heard("found", chime) { on { it.updates.check(false) } }; assertEquals("Roost 0.9.0 is available", app.note!!.text); assertEquals("0.9.0", app.s.toldVersion); heard("told once", emptyList()) { on { it.updates.check(false) } } }
    /** Behind a window, the tour, the setup or the page after a crash: told as soon as that is over, and only then it counts as told. */
    private fun behind(what: String, before: (Settings) -> Settings, cover: (App) -> Unit, away: () -> Unit) { open(before); github(); on(cover); val looked = app.s.lastCheck; heard("$what: nothing yet", emptyList()) { on { it.updates.check(false) } }; assertNull(what, app.note); assertEquals("$what: not told", "", app.s.toldVersion); assertEquals("$what: the next start looks again", looked, app.s.lastCheck)
        sounds.heard.clear(); away(); settle(600); assertEquals(what, "Roost 0.9.0 is available", app.note?.text); assertEquals("0.9.0", app.s.toldVersion); assertEquals("$what: it chimes once", 1, sounds.heard.count { it == FireSound.Notify }); assertEquals(NOW, app.s.lastCheck) }
    @Test fun foundBehindAWindow() = behind("a window", { it }, { it.show(AboutWindow(it)) }) { press(Btn.A) }
    @Test fun foundBehindTheTour() = behind("the tour", { it.copy(tourDone = false, controller = 1) }, { assertTrue(it.top is Tour) }) { press(Btn.START) }
    @Test fun foundBehindTheSetup() = behind("the setup", { it }, { it.open(SetupScreen(it)) }) { on { it.goHome() } }
    @Test fun foundAfterACrash() = behind("the page after a crash", { it }, { it.open(CrashScreen(it, "x")) }) { press(Btn.A) }
    @Test fun foundWhileAway() = behind("another app", { it }, { it.onScreen(false) }) { on { it.onScreen(true) } }
    /** A message that is on the screen stays there for its time; the new version comes after it. */
    @Test fun foundBesideAMessage() { open(); github(); on { it.say("Copied"); it.updates.check(false) }; assertEquals("Copied", app.note!!.text); settle(FireMessageSpec.SHOW_MS + 300); assertEquals("Roost 0.9.0 is available", app.note!!.text) }
    /** One that was pressed for meanwhile isn't told a second time. */
    @Test fun askedForMeanwhile() { open(); github(); on { it.show(AboutWindow(it)); it.updates.check(false); it.updates.check(true); it.closeAll() }; settle(600); assertNull(app.note); assertNull(app.updates.untold) }

    /** An ember or a coal chimes in place of the sound of the press; without one it is silent after a press. */
    @Test fun messagesAfterAPress() { open({ it.copy(controller = 1) }); for ((what, f) in listOf<Pair<String, (App) -> Unit>>("an ember" to { it.say("Copied") }, "a coal" to { it.say("Try again", false) })) { heard(what, chime) { on { a -> a.sounds.once { a.sounds.select(); f(a) } } } }
        heard("neither", listOf(FireSound.Select)) { on { a -> a.sounds.once { a.sounds.select(); a.say("x", null) } } }; heard("neither, but by itself", chime) { on { it.say("x", null) } }
        on { it.open(SettingsPage(it, 5)); it.top!!.focus.at = "log" }; heard("Copied", chime) { press(Btn.A) } }
    @Test fun whatHearthSetsIsSilent() { device.hearth = true; make { it.copy(matchHearth = true, controller = 1) }; app.link.take(hearth); app.start(); show { Root(app) }; on { it.open(SettingsPage(it, 3)) }
        fun tap(id: String) { val r = app.top!!.focus.places[id]!!; rule.onRoot().performTouchInput { down(r.center); up() }; settle(600) }
        for (id in listOf("theme:2", "acc:3")) { /* it has to be in sight for a finger */ on { it.top!!.focus.at = if (id == "acc:3") "acc:0" else id }; settle(600); heard("$id, a finger", emptyList()) { tap(id) }; assertEquals("Hearth sets this. See Settings, Hearth", app.note!!.text); assertEquals("the focus went along", id, at); settle(6000); assertNull(app.note); heard("$id, A", emptyList()) { press(Btn.A) }; assertNull(app.note); assertTrue(app.top!!.hints.none { it.btn == Btn.A }) } }

    /** Not on the screen: nothing sounds. Back there, each message comes once, with its chime, one after the other. */
    @Test fun whileAway() { open(); heard("away", emptyList()) { on { it.onScreen(false); it.say("Roost is on"); it.say("Roost is on"); it.say("That image can’t be read. Choose another one", false); it.chime() } }; assertNull(app.note)
        heard("back", chime) { on { it.onScreen(true) } }; assertEquals("Roost is on", app.note!!.text); heard("the second", chime) { settle(FireMessageSpec.SHOW_MS) }; assertEquals("That image can’t be read. Choose another one", app.note!!.text); heard("and no more", emptyList()) { settle(6000) }; assertNull(app.note); heard("nothing is left", emptyList()) { on { it.onScreen(false); it.onScreen(true) } } }
    @Test fun aDownloadWhileAway() { open(); github(); on { it.updates.check(true) }; heard("away", emptyList()) { on { it.onScreen(false); it.updates.download() } }; assertEquals("Android is asked as before", 1, device.installs); heard("back: once", chime) { on { it.onScreen(true) } } }
    /** An answer that takes a moment is still one sound. */
    private class Later : CoroutineDispatcher() { val l = ArrayList<Runnable>(); override fun dispatch(context: CoroutineContext, block: Runnable) { synchronized(l) { l += block } }; fun run() { while (true) { val r = synchronized(l) { l.removeFirstOrNull() } ?: return; r.run() } } }
    @Test fun neverBoth() { val d = Later(); io = d; open({ it.copy(controller = 1) }); fun settled() { repeat(4) { d.run(); settle() } }; val mine = List(4) { Place.UP }; settled()
        on { it.show(CombinationWindow(it, CombinationWindow.Job.SET)) }; on { a -> mine.forEach { a.tap(it) } }; heard("confirm", listOf(FireSound.Select)) { press(Btn.START) }; on { a -> mine.forEach { a.tap(it) } }; heard("saved", chime) { press(Btn.START); settled() }; assertEquals("Combination set", app.note!!.text); assertTrue(keeper.combination.set)
        device.pad = false; on { it.dropCombination() }; on { it.top!!.focus.at = "b:1" }; heard("removed", chime) { press(Btn.A); settled() }; assertFalse(keeper.combination.set) }

    // ---- the preview of a theme ----
    private fun panel(): String { val p = rule.onNodeWithTag("about", useUnmergedTree = true).fetchSemanticsNode(); return rule.onAllNodes(hasAnyAncestor(hasTestTag("about")), useUnmergedTree = true).fetchSemanticsNodes().filter { SemanticsProperties.Text in it.config }.joinToString(" | ") { n -> assertTrue("inside the panel", n.boundsInRoot.bottom <= p.boundsInRoot.bottom - 17 * u); n.config[SemanticsProperties.Text].joinToString("") { it.text } } }
    private fun preview() { device.hearth = true; open({ it.copy(controller = 1, theme = "Dark") }) { it.link.take(hearth) }; on { it.open(SettingsPage(it, 3)) }
        for (t in FireTheme.entries) { assertEquals("theme:${t.ordinal}", at); assertEquals("PREVIEW · ${t.word.uppercase()} | ${t.about}", panel()); val s = rule.onAllNodes(hasText(t.about), useUnmergedTree = true).fetchSemanticsNodes().single(); val l = ArrayList<TextLayoutResult>(); s.config[SemanticsActions.GetTextLayoutResult].action!!(l); assertFalse("its sentence is whole", l[0].hasVisualOverflow); press(Btn.DOWN) }
        assertTrue(panel(), panel().startsWith("ABOUT THIS SETTING | Accent colour")); press(Btn.UP); assertTrue(panel().startsWith("PREVIEW")); on { it.top!!.focus.at = "sounds" }; assertTrue(panel().startsWith("ABOUT THIS SETTING | Interface sounds")); on { it.top!!.focus.at = "back" }; assertTrue(panel().startsWith("ABOUT THIS SETTING"))
        on { it.change { s -> s.copy(matchHearth = true) }; it.top!!.focus.at = "theme:0" }; assertTrue(panel(), panel().startsWith("ABOUT THIS SETTING | Light | Set in Hearth")) }
    @Test fun thePreview() = preview()
    @Test @Config(qualifiers = SMALL) fun thePreviewOnTheSmallestScreen() = preview()
    @Test @Config(qualifiers = SQUARE) fun noPanelNoPreview() { open(); on { it.open(SettingsPage(it, 3)) }; assertEquals(0, texts("PREVIEW · LIGHT").size) }

    // ---- the words every app shares ----
    @Test fun theSharedWords() { make(); val l = app.settingsPages().flatMap { it.rows }.associate { it.title to it.sub }; for ((t, s) in listOf("Interface sounds" to "When you move, select or go back", "Sound volume" to "Next to games and videos", "Vibration" to "A short tick when the focus moves", "Animations" to "The splash and everything that moves", "Button layout" to "Which button confirms", "Letter on the button" to "The letter printed on the button", "What changed" to "In the version you have", "Run the setup again" to "Your settings stay as they are")) { assertTrue(t, t in l); assertEquals(t, s, l[t]) } }

    // ---- "About this setting" always fits ----
    /** Every text the panel can show, in its place on the page: with and without Hearth, a combination, a picture, a controller and permissions, and each state of the row for updates. */
    private fun everyText(scale: Float) { RuntimeEnvironment.setFontScale(scale); val cut = HashSet<String>(); val seen = HashSet<String>(); FireAboutFit.cut = { t, x -> cut += "$t: $x" }; device.hearth = true; open({ it.copy(controller = 1, wallpaper = "x") })
        fun all(vararg pages: Int) { for (p in pages) { on { it.goHome(); it.open(SettingsPage(it, p)) }; for (r in app.settingsPages()[p].rows) { on { it.top!!.focus.at = if (r.id == "accent") "acc:0" else r.id }; if (r.id.startsWith("theme:") && !r.locked) continue; assertTrue("${r.id}: ${panel()}", panel().endsWith(" | " + r.about)); seen += r.about } } }
        all(0, 1, 2, 3, 4, 5); on { it.link.take(hearth.copy(blur = 7)); it.change { s -> s.copy(matchHearth = true, hearthButtons = true) }; keeper.combination.save(List(4) { Place.UP }); it.combinationChanged() }; all(0, 1, 2, 3, 4)
        device.pad = false; on { it.change { s -> s.copy(controller = 2) }; it.link.take(null) }; all(0, 1, 2)
        device.hearth = true; on { it.link.take(hearth) }; all(0); github(); for (v in listOf("0.1.0", "0.9.0", "")) { app.updates.fetch = { if (v.isEmpty()) throw java.io.IOException() else json(v) }; on { it.updates.check(true) }; on { it.goHome(); it.open(SettingsPage(it, 5)) }; assertTrue(panel(), panel().endsWith(app.updates.state.about)); seen += app.updates.state.about }
        assertEquals(emptySet<String>(), cut); assertTrue("${seen.size}", seen.size >= 45); println("ABOUT ${seen.size} texts, longest ${seen.maxOf { it.length }}") }
    @Test @Config(qualifiers = SMALL) fun everyTextFits() = everyText(1f)
    @Test @Config(qualifiers = SMALL) fun everyTextFitsWithTheLargestLetters() = everyText(2f)
    @Test fun everyTextFitsOnAHandheld() = everyText(1f)

    // ---- licences ----
    @Test fun oneRowForAndroidX() { make(); val l = app.licences(); assertEquals(1, l.count { "AndroidX" in it.name || "Compose" in it.name }); val x = l.single { it.name == "AndroidX and Jetpack Compose" }; val above = x.text.substringBefore("Apache License\n"); assertEquals("The Android Open Source Project", x.owner); assertTrue("the owner", x.owner in above)
        for (n in listOf("Jetpack Compose", "Activity", "Core", "Lifecycle", "Annotation", "Arch Core", "Autofill", "Collection", "Concurrent", "CustomView", "Emoji2", "Graphics", "Interpolator", "ProfileInstaller", "SavedState", "Startup", "Tracing", "VersionedParcelable")) assertTrue(n, Regex("(?m)^- (AndroidX )?$n(:|$)").containsMatchIn(above)); assertEquals(listOf("Roost", "AndroidX and Jetpack Compose", "Kotlin", "kotlinx.coroutines", "kotlinx.serialization", "JetBrains Annotations", "Guava ListenableFuture", "Fraunces"), l.map { it.name }) }
}
