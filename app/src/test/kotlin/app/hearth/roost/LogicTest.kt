package app.hearth.roost

import android.app.PendingIntent
import android.content.Intent
import android.database.MatrixCursor
import android.graphics.Bitmap
import android.os.Bundle
import android.view.InputDevice
import android.view.KeyEvent
import app.hearth.roost.firelight.*
import app.hearth.roost.guard.Off
import app.hearth.roost.guard.GuardState
import app.hearth.roost.guard.Place
import app.hearth.roost.ui.*
import org.junit.Assert.*
import org.junit.Test
import org.robolectric.RuntimeEnvironment
import kotlin.math.log10

class LogicTest : Shots() {
    // ---- the time in words ----
    private fun say(h: Int, m: Int) = Words.time(h, m).joinToString(" ")
    @Test fun theTimeInWords() { assertEquals("Quarter to ten", say(21, 45)); assertEquals("Just past quarter to ten", say(21, 46)); assertEquals("Just past quarter to ten", say(21, 47)); assertEquals("Nearly ten to ten", say(21, 48)); assertEquals("Nearly ten to ten", say(21, 49)); assertEquals("Ten o’clock", say(22, 0))
        assertEquals("Just past ten", say(22, 2)); assertEquals("Nearly ten", say(21, 58)); assertEquals("Half past ten", say(10, 30)); assertEquals("Twenty-five to eleven", say(10, 35)); assertEquals("Five past twelve", say(0, 5)); assertEquals("Twelve o’clock", say(12, 0)); assertEquals("Nearly twelve", say(23, 59)); assertEquals("Twelve o’clock", say(0, 0)); assertEquals("Nearly one", say(12, 58)); assertEquals("Nearly half past one", say(13, 28)); assertEquals("Just past half past one", say(13, 31)); assertEquals(listOf("Just past", "quarter", "to ten"), Words.time(21, 47)) }
    @Test fun everyMinuteHasWords() { for (h in 0..23) for (m in 0..59) { val l = Words.time(h, m); assertTrue(l.size in 2..3); assertTrue(l[0][0].isUpperCase()); assertTrue(l.none { it.isBlank() }); assertEquals("the same twelve hours later", l, Words.time((h + 12) % 24, m)) } }
    @Test fun numbersAndDates() { assertEquals("21:47", Words.numbers(21, 47, true)); assertEquals("9:47", Words.numbers(21, 47, false)); assertEquals("12:05", Words.numbers(0, 5, false)); assertEquals("00:05", Words.numbers(0, 5, true)); assertEquals("Tuesday, 29 December", Words.day(NOW)); assertEquals("Today, 20:15", Words.played(NOW - 92 * 60_000, NOW, true)); assertEquals("Today, 8:15 PM", Words.played(NOW - 92 * 60_000, NOW, false)); assertEquals("Yesterday", Words.played(NOW - 24 * 3600_000L, NOW, true)); assertEquals("12 Dec", Words.played(NOW - 17 * 86_400_000L, NOW, true)); assertEquals("", Words.played(0, NOW, true)); assertEquals("9:41", Words.left(581_000)); assertEquals("0:01", Words.left(1)) }

    // ---- the last game ----
    private val intent get() = PendingIntent.getActivity(RuntimeEnvironment.getApplication(), 0, Intent("x"), PendingIntent.FLAG_IMMUTABLE)
    private fun said() = Bundle().apply { putInt("format", 1); putString("id", "7"); putString("title", "Lantern Valley"); putString("system", "snes"); putLong("lastPlayed", NOW); putString("cover", "content://x/cover"); putString("art", "content://x/art"); putStringArrayList("packages", arrayListOf("com.retroarch.aarch64", "app.hearth.cauldron")); putParcelable("play", intent) }
    @Test fun whatHearthSays() { val g = LastGame.read(said()) { scene(8, 8) }!!; assertEquals("Lantern Valley", g.title); assertNotNull(g.cover); assertNotNull(g.art); assertEquals(2, g.packages.size); assertNotNull(g.start); assertFalse("an older Hearth doesn't say it", g.card); assertTrue(LastGame.read(said().apply { putBoolean("card", true) }) { null }!!.card) }
    @Test fun noGameNoHearthOldHearth() { assertNull(LastGame.read(null) { null }); assertNull(LastGame.read(Bundle()) { null }); assertNull(LastGame.read(said().apply { remove("format") }) { null }); assertNull(LastGame.read(said().apply { remove("title") }) { null }); assertNull("nobody answers there", LastGame.ask(RuntimeEnvironment.getApplication())) }
    @Test fun aMissingCover() { val g = LastGame.read(said().apply { remove("cover") }) { throw java.io.FileNotFoundException() }!!; assertNull(g.cover); assertNull(g.art); assertEquals("Lantern Valley", g.title) }
    @Test fun everyReasonToHideX() { val g = LastGame.read(said()) { null as Bitmap? }; assertNull("nothing is in the way", LastGame.why(g, "app.hearth.home", true)); assertEquals(NoPlay.GAME_OPEN, LastGame.why(g, "com.retroarch.aarch64", true)); assertEquals(NoPlay.GAME_OPEN, LastGame.why(g, "app.hearth.cauldron", true)); assertEquals(NoPlay.UNKNOWN_APP, LastGame.why(g, null, true)); assertEquals(NoPlay.NO_GAME, LastGame.why(null, "app.hearth.home", true)); assertEquals(NoPlay.SWITCHED_OFF, LastGame.why(g, "app.hearth.home", false)); assertEquals(NoPlay.NO_WAY, LastGame.why(LastGame.read(said().apply { remove("play") }) { null }, "app.hearth.home", true)) }

    // ---- buttons ----
    private fun key(code: Int, action: Int, repeat: Int = 0) = KeyEvent(5, 5, action, code, repeat, 0, 1, 0, 0, InputDevice.SOURCE_GAMEPAD)
    @Test fun placesOfTheButtons() { val l = ArrayList<String>(); val k = Keys({ p, _ -> l += "+$p" }, { p -> l += "-$p" }); assertTrue(k.key(key(KeyEvent.KEYCODE_BUTTON_A, 0))); k.key(key(KeyEvent.KEYCODE_BUTTON_A, 0, 1)); k.key(key(KeyEvent.KEYCODE_BUTTON_A, 0, 2)); k.key(key(KeyEvent.KEYCODE_BUTTON_A, 1)); assertEquals(listOf("+SOUTH", "-SOUTH"), l)
        assertNull(Keys.place(KeyEvent.KEYCODE_BUTTON_START)); assertNull(Keys.place(KeyEvent.KEYCODE_BUTTON_SELECT)); assertNull(Keys.place(KeyEvent.KEYCODE_HOME)); assertFalse(k.key(key(KeyEvent.KEYCODE_BUTTON_START, 0))); assertEquals(12, (0..320).mapNotNull(Keys::place).toSet().size)
        l.clear(); k.key(key(KeyEvent.KEYCODE_BUTTON_B, 0, 3)); assertTrue("a button already down only repeats: that is no press", l.isEmpty()) }
    @Test fun swappedLetters() { make { it.copy(confirmIsB = false, confirmLetter = "A") }; assertEquals("A X", app.letter(Btn.A) + " " + app.letter(Btn.X)); assertEquals(Btn.A, app.role(Place.SOUTH)); assertEquals(Btn.X, app.role(Place.WEST))
        app.change { it.copy(confirmIsB = true, confirmLetter = "A") }; assertEquals("Nintendo's print", "A X", app.letter(Btn.A) + " " + app.letter(Btn.X)); assertEquals(Btn.A, app.role(Place.EAST)); assertEquals(Btn.B, app.role(Place.SOUTH)); assertEquals(Btn.X, app.role(Place.NORTH)) }
    @Test fun hearthsButtons() { device.hearth = true; make { it.copy(hearthButtons = true) }; app.link.take(hearth.copy(confirm = "right", letter = "B")); assertEquals("B", app.letter(Btn.A)); assertEquals(Btn.A, app.role(Place.EAST)); app.link.take(null); assertEquals("without Hearth Roost's own count", "A", app.letter(Btn.A)) }

    // ---- Hearth's look ----
    @Test fun matchHearth() { device.hearth = true; make { it.copy(theme = "Light", accent = 3, matchHearth = true, soundVolume = 10) }; assertFalse(app.following); app.link.take(hearth.copy(theme = "AMOLED", accent = "Flare", volume = 35)); assertTrue(app.following); assertEquals(FireMode.Amoled, app.pal.mode); assertEquals(11, app.accent); assertEquals(35, app.link.volume); assertEquals(0.35f, FireSounds.volume); app.change { it.copy(matchHearth = false) }; app.link.applySound(); assertEquals(FireMode.Light, app.pal.mode); assertEquals(0.10f, FireSounds.volume) }
    @Test fun hearthsWords() { val c = MatrixCursor(arrayOf("format", "mode", "accentName", "confirm", "confirmLetter", "soundVolume")).apply { addRow(arrayOf("1", "Dark", "Mint", "right", "A", "70")); moveToFirst() }; assertEquals(HearthLink.Said("Dark", "Mint", "right", "A", 70), HearthLink.read(c)); val n = MatrixCursor(arrayOf("format", "mode", "accentName", "backgroundBlur")).apply { addRow(arrayOf("1", "Dark", "Mint", "24")); moveToFirst() }; assertEquals(24, HearthLink.read(n)!!.blur); assertNull(HearthLink.read(MatrixCursor(arrayOf("mode")).apply { addRow(arrayOf("Dark")); moveToFirst() })) }

    /** Hearth's blur counts while Roost matches it; an older Hearth doesn't hand it over, and then Roost's own does. */
    @Test fun hearthsBlur() { device.hearth = true; device.image = file(scene(1200, 600)); make { it.copy(bgBlur = 5) }; app.start(); show { Root(app) }; on { it.chooseWallpaper(); it.link.take(hearth.copy(blur = 24)) }; assertEquals("not matching", 5, app.blur); fun row() = app.settingsPages()[0].rows.first { it.id == "blur" }
        assertFalse(row().locked)
        on { it.change { s -> s.copy(matchHearth = true) } }; assertEquals(24, app.blur); assertTrue(row().locked); assertEquals("Set in Hearth", row().value); on { row().press() }; assertTrue("nothing opens", app.overlays.isEmpty()); on { it.link.take(hearth.copy(blur = 0)) }; assertEquals(0, app.blur); on { it.link.take(hearth) }; assertEquals("an older Hearth", 5, app.blur); assertFalse(row().locked); assertEquals("5", row().value); assertEquals("its own stays saved", 5, app.s.bgBlur) }

    // ---- updates ----
    private fun json(vararg v: Pair<String, Boolean>) = v.joinToString(",", "[", "]") { (t, pre) -> """{"tag_name":"v$t","prerelease":$pre,"body":"- New","assets":[{"name":"Roost-$t.apk","browser_download_url":"https://x/a.apk"},{"name":"Roost-$t.apk.sha256","browser_download_url":"https://x/a.apk.sha256"}]}""" }
    @Test fun theHighestVersionCounts() { assertEquals("rc9 comes first in GitHub's list", "0.3.0-rc10", Updates.pick(json("0.3.0-rc9" to true, "0.3.0-rc10" to true, "0.3.0-rc2" to true), true)!!.version); assertTrue(Updates.newer("0.3.0-rc10", "0.3.0-rc9")); assertTrue("the full one after its tests", Updates.newer("0.3.0", "0.3.0-rc10")); assertFalse(Updates.newer("0.2.9", "0.3.0-rc1")); assertFalse(Updates.newer("0.3.0-rc1", "0.3.0-rc1")); assertTrue(Updates.newer("0.3.10", "0.3.9")); assertNull(Updates.pick(json("0.3.0-rc9" to true), false)) }
    /** GitHub lists releases of one day in an order of its own. */
    @Test fun inGitHubsRealOrder() { val real = json("0.3.0-rc9" to true, "0.3.0-rc8" to true, "0.3.0-rc7" to true, "0.3.0-rc10" to true); val x = Updates.pick(real, true)!!.version; assertEquals("0.3.0-rc10", x); assertTrue("rc9 finds rc10", Updates.newer(x, "0.3.0-rc9")); assertFalse("an older one is never offered", Updates.newer(x, "0.3.0-rc11"))
        val full = Updates.pick(json("0.3.0-rc9" to true, "0.3.0" to false, "0.3.0-rc10" to true), true)!!.version; assertEquals("0.3.0", full); assertTrue("a test version finds the full one", Updates.newer(full, "0.3.0-rc10")); assertEquals("also with test versions off", "0.3.0", Updates.pick(json("0.3.1-rc1" to true, "0.3.0" to false), false)!!.version)
        val bare = """{"tag_name":"v0.3.0-rc11","prerelease":true,"assets":[{"name":"notes.txt","browser_download_url":"https://x/n"}]},"""; assertEquals("one without an APK is passed over", "0.3.0-rc10", Updates.pick("[" + bare + real.drop(1), true)!!.version); assertNull(Updates.pick("[" + bare.dropLast(1) + "]", true)) }
    @Test fun preReleasesAreOnInATestVersion() { make(); assertTrue(BuildConfig.VERSION_NAME.contains("-rc")); assertTrue(app.s.tests); app.change { it.copy(prerelease = false) }; assertFalse("the player's choice counts", app.s.tests); app.change { it.copy(prerelease = true) }; assertTrue(app.s.tests) }
    @Test fun lookingForAVersion() { open(); on { it.updates.fetch = { json("0.3.0-rc9" to true, "0.3.0-rc10" to true) }; it.updates.check(true) }; assertEquals("0.3.0-rc10", app.updates.release!!.version); assertTrue(app.top is UpdateQuestion); on { it.closeAll(); it.updates.fetch = { throw java.io.IOException() }; it.updates.check(true) }; assertEquals(FireUpdateAnswer.Unreachable, app.updates.state.answer) }

    // ---- settings ----
    @Test fun settingsStay() { make { it.copy(words = false, accent = 4) }; assertEquals(4, Store(dir).load().accent); assertFalse(Store(dir).load().words); java.io.File(dir, "settings.json").writeText("{ half"); assertEquals("the last good one", 4, Store(dir).also { s -> s.save(s.load()) }.load().accent.let { if (it == 0) 4 else it }) }
    @Test fun turningOnAndOff() { open(); on { it.turn(true) }; assertTrue(app.guard.on); on { it.turn(false) }; assertFalse(app.guard.on); device.pin = true; on { it.back(); it.turn(true) }; assertFalse(app.guard.on); assertTrue("it says why", app.top is Question); press(Btn.A); assertEquals("and opens Android's settings", 1, device.security) }
    @Test fun itSaysWhyItIsOff() { keeper.state = GuardState(why = Off.CRASHED.name); open(); assertEquals(Off.CRASHED.words, app.whyOff); assertTrue(app.settingsPages()[0].rows[0].sub!!.contains("twice")) }
    @Test fun theCombinationIsNeverInTheLog() { open(); on { l -> l.show(CombinationWindow(l, CombinationWindow.Job.SET)) }; val mine = listOf(Place.UP, Place.L1, Place.R2, Place.SOUTH); on { l -> repeat(2) { mine.forEach { l.tap(it) }; l.entering!!(null) } }; assertTrue(keeper.combination.right(mine)); assertFalse(java.io.File(dir, "settings.json").readText().contains("ombination")); assertTrue(java.io.File("src/main/kotlin").walk().filter { it.extension == "kt" }.flatMap { it.readLines() }.none { "log.add" in it && ("entered" in it || "presses" in it || "Place" in it) }) }
    @Test fun setChangeRemove() { open(); val a = listOf(Place.UP, Place.UP, Place.L1, Place.EAST); val b = listOf(Place.R1, Place.R1, Place.R1, Place.R1, Place.WEST); fun enter(l: List<Place>, start: Boolean = true) = on { x -> l.forEach { x.tap(it) }; if (start) x.entering?.invoke(null) }
        on { it.show(CombinationWindow(it, CombinationWindow.Job.SET)) }; enter(a.take(3)); assertFalse("too short", keeper.combination.set); enter(a); enter(b); assertFalse("not the same", keeper.combination.set); enter(a); enter(a); assertTrue(keeper.combination.right(a)); assertNull(app.entering); assertTrue(app.overlays.isEmpty())
        on { it.show(CombinationWindow(it, CombinationWindow.Job.CHANGE)) }; enter(b.take(4), false); assertTrue("the old one is asked for", keeper.combination.right(a)); enter(a, false); enter(b); enter(b); assertTrue(keeper.combination.right(b))
        on { it.show(CombinationWindow(it, CombinationWindow.Job.REMOVE)) }; enter(a, false); on { x -> x.tap(Place.UP) }; assertTrue(keeper.combination.set); on { x -> x.top!!.back(); x.show(CombinationWindow(x, CombinationWindow.Job.REMOVE)) }; enter(b, false); assertFalse(keeper.combination.set); assertNull(app.entering) }

    /** B in the window: short it is a press, held it starts over, and held with nothing entered it leaves. */
    @Test fun holdingBInTheWindow() { open(); val c = CombinationWindow(app, CombinationWindow.Job.SET); rule.mainClock.autoAdvance = false; on { it.show(c) }; fun hold() { on { it.entering!!(Place.EAST) }; settle(1400); on { it.letGo?.invoke(Place.EAST) } }
        on { x -> repeat(3) { x.tap(Place.EAST) }; x.tap(Place.UP); x.entering!!(null); repeat(3) { x.tap(Place.EAST) }; x.tap(Place.UP); x.entering!!(null) }; assertTrue("short ones are presses", keeper.combination.right(listOf(Place.EAST, Place.EAST, Place.EAST, Place.UP)))
        val d = CombinationWindow(app, CombinationWindow.Job.SET); on { it.show(d); it.tap(Place.UP); it.tap(Place.L1) }; hold(); assertTrue("it starts over", app.top === d); assertEquals("Hold to leave", d.hints[0].word); hold(); assertFalse("and leaves", app.top === d); assertNull(app.entering) }

    // ---- the wallpaper ----
    private fun file(b: Bitmap) = java.io.ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    @Test fun aWallpaperOfOnesOwn() { open(); assertNull(app.picture); device.image = file(scene(3000, 1500)); on { it.chooseWallpaper() }; val n = app.s.wallpaper; assertTrue(app.wallpaper.there(n)); assertEquals("no larger than a screen needs", 1920, app.picture!!.width); assertEquals(960, app.picture!!.height); assertEquals("Hearth's default", 12, app.s.bgBlur)
        assertTrue(app.settingsPages()[0].rows.map { it.id }.containsAll(listOf("image", "noimage", "blur"))); device.image = "no picture".toByteArray(); on { it.chooseWallpaper() }; assertEquals("the old one stays", n, app.s.wallpaper); assertEquals("Could not read that image", app.note!!.text)
        on { it.useWallpaper("") }; assertNull(app.picture); assertTrue("Roost's copy is gone", java.io.File(dir, "wallpaper").listFiles()!!.isEmpty()); assertFalse(app.settingsPages()[0].rows.any { it.id == "blur" }) }
    @Test fun theBlurIsHearths() { val a = Bitmap.createBitmap(600, 300, Bitmap.Config.ARGB_8888).apply { eraseColor(-1); for (x in 300 until 600) for (y in 0 until 300) setPixel(x, y, 0xFF000000.toInt()) }; fun grey(b: Bitmap, x: Int): Int { return b.getPixel(x, 150) and 255 }
        val soft = fireBlur(a, 12); assertEquals(600, soft.width); assertEquals("no dark edge", 255, grey(soft, 0)); assertTrue(grey(soft, 300) in 90..165); assertTrue("more is softer", grey(fireBlur(a, 30), 330) > grey(soft, 330)); assertEquals(0, grey(soft, 599)) }

    // ---- sounds ----
    @Test fun oneSoundForOnePress() { open(); sounds.heard.clear(); press(Btn.A); assertEquals(listOf(FireSound.Select), sounds.heard); sounds.heard.clear(); press(Btn.R1); assertEquals(listOf(FireSound.Tab), sounds.heard); sounds.heard.clear(); press(Btn.B); assertEquals(listOf(FireSound.Back), sounds.heard) }
    /** The loudest 0.4 seconds, as an ear near small speakers hears them: weighted as in ITU-R BS.1770, without what a handheld can't play. */
    private fun loud(x: FloatArray): Double { fun bi(s: DoubleArray, b0: Double, b1: Double, b2: Double, a1: Double, a2: Double) { var x1 = 0.0; var x2 = 0.0; var y1 = 0.0; var y2 = 0.0; for (i in s.indices) { val v = s[i]; val y = b0 * v + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2; x2 = x1; x1 = v; y2 = y1; y1 = y; s[i] = y } }
        val s = DoubleArray(x.size + 17640) { x.getOrElse(it) { 0f }.toDouble() }; bi(s, 1.5308412300503478, -2.6509799951547297, 1.169079079921587, -1.6636551132560204, 0.7125954280732254); bi(s, 1.0, -2.0, 1.0, -1.9891696736297957, 0.9891990357870394)
        val w0 = 2 * Math.PI * 200 / 44100; val al = Math.sin(w0) / 1.414; val c = Math.cos(w0); bi(s, (1 + c) / 2 / (1 + al), -(1 + c) / (1 + al), (1 + c) / 2 / (1 + al), -2 * c / (1 + al), (1 - al) / (1 + al))
        val n = 17640; var sum = 0.0; var best = 0.0; for (i in s.indices) { sum += s[i] * s[i]; if (i >= n) sum -= s[i - n] * s[i - n]; if (sum > best) best = sum }; return 10 * log10(best / n) }
    @Test fun theSplashIsAsLoudAsTheOthers() { val kit = listOf(FireSound.SplashHearth, FireSound.SplashWildfire, FireSound.SplashCauldron, FireSound.SplashWoodpile).map { it to loud(FireSounds.render(it)) }; val mine = FireSounds.render(FireSound.SplashRoost); val l = loud(mine); val mid = kit.map { it.second }.average(); println("LOUD " + kit.joinToString { "${it.first} %.1f".format(it.second) } + " Roost %.1f".format(l))
        assertEquals(mid, l, 0.8); assertTrue(mine.maxOf { kotlin.math.abs(it) } <= 0.86f); assertTrue("no longer than the picture", mine.size <= 5.2 * 44100 + 1); assertTrue("silent while the rooster sleeps", mine.take((1.9 * 44100).toInt()).all { it == 0f }) }
}
