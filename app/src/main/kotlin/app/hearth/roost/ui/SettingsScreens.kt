package app.hearth.roost.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.hearth.roost.BuildConfig
import app.hearth.roost.Words
import app.hearth.roost.firelight.*

/** One row of a settings page. [about] is the text of the panel "About this setting": it never scrolls, so a test measures each one. */
class SetRow(val id: String, val title: String, val about: String, val sub: String? = null, val value: String? = null, val on: Boolean? = null, val locked: Boolean = false, /** Locked by Hearth: a lock at its end, and a finger is told so. Else it is locked for another reason, which its line says. */ val lock: Boolean = locked, /** Only read: nothing happens on it. */ val read: Boolean = false, val head: String? = null, val opens: Boolean = true, /** One of several: lit when it is the chosen one. */ val ember: Boolean? = null, val press: () -> Unit = {})
class SetPage(val name: String, val card: FireCardSpec?, val rows: List<SetRow>)

/** Every page with its rows, as they stand right now. */
fun App.settingsPages(): List<SetPage> {
    val s = s; val byHearth = following; val volume = link.volume
    fun flip(id: String, title: String, sub: String?, about: String, on: Boolean, head: String? = null, locked: Boolean = false, set: (Boolean) -> Unit) = SetRow(id, title, about, sub, on = on, head = head, locked = locked) { set(!on) }
    /** Why a row is locked, and where to change it. */
    fun fromHearth(switch: String, what: String) = "Set in Hearth: $switch is on, so $what from Hearth. Turn ${if (switch == "Match Hearth") switch else "it"} off on the Hearth page to choose here."
    fun locked(): () -> Unit = { say("Hearth sets this. See Settings, Hearth", null, todo = true) }
    val lock = SetPage("Lockscreen", FireCardSpec(FireIcons.moon, "Lockscreen", if (guard.on) "On, with the time in ${if (s.words) "words" else "numbers"}" else "Off", mark = FireApp.Roost), listOfNotNull(
        flip("on", "Roost", if (guard.on) "Android’s own lockscreen is off" else if (grants.pin) "Android has a PIN, pattern or password" else whyOff ?: "Android’s own lockscreen stays as it is", "On, Roost shows each time the device wakes, in place of Android’s own lockscreen. Off puts Android’s back as it was.", guard.on, "Roost") { v -> turn(v) },
        SetRow("try", "Try it now", "Shows your lockscreen once, as it is set here. Nothing on the device changes by it.", "Shows it once", opens = false) { tryIt() },
        SetRow("remove", "Before you uninstall Roost", "Turn Roost off first. Uninstalling can’t bring Android’s lockscreen back, only Roost can.", "Turn it off here first", read = true, opens = false),
        SetRow("clock", "Time", "In words the time is said the way you would say it. The exact time then stands small at the top.", value = if (s.words) "Words" else "Numbers", head = "Clock") { show(Choose(this, "Time", listOf("Words", "Numbers"), if (s.words) 0 else 1, listOf("“Just past quarter to ten”", "“${Words.numbers(21, 47, device.h24())}”")) { i -> change { it.copy(words = i == 0) } }) },
        if (!link.there) SetRow("game", "Last played game", "Hearth is the launcher of the Firelight family. Roost works without it.", "Needs Hearth", locked = true, lock = false, head = "Game", opens = false)
        else flip("game", "Last played game", "From Hearth", if (controller) "Shows the game you played last, and ${letter(Btn.X)} goes back to it. While a game is still open, ${letter(Btn.X)} is hidden, so nothing unsaved gets lost." else "Shows the game you played last, and “Hold to play” goes back to it. While a game is still open, that hint is hidden, so nothing unsaved gets lost.", s.lastGame, "Game") { v -> change { it.copy(lastGame = v) } },
        if (!link.there) SetRow("art", "Artwork of the last game", "Hearth is the launcher of the Firelight family. Roost works without it.", "Needs Hearth", locked = true, lock = false, head = "Background", opens = false)
        else flip("art", "Artwork of the last game", "From Hearth, blurred", "The background of the game you played last, softened by “Background blur”. Roost keeps a copy, so it is there at once.", s.lastArt, "Background") { v -> useArt(v) },
        SetRow("image", "Choose an image", "Your own picture behind the lockscreen. Roost keeps a copy, so it stays when you move or delete the picture.", if (showsArt) "Shows when a game has no artwork" else if (s.wallpaper.isEmpty()) "Using the background of the theme" else "Custom image in use") { chooseWallpaper() },
        if (s.wallpaper.isNotEmpty()) SetRow("noimage", "Remove image", "Brings the background of the theme back. Your own picture stays where it is.", opens = false) { sounds.back(); useWallpaper("") } else null,
        if (s.wallpaper.isNotEmpty() || showsArt) SetRow("blur", "Background blur", if (link.blur != null) fromHearth("Match Hearth", "the blur comes") else if (showsArt) "Softens the picture behind the lockscreen, as in Hearth. At 0 it is sharp." else "Softens your custom background image, as in Hearth. At 0 it is sharp.", if (showsArt) "Softens the picture behind the lockscreen" else "Softens your custom background image", value = if (link.blur != null) "Set in Hearth" else if (s.bgBlur == 0) "Off" else "${s.bgBlur}", locked = link.blur != null, press = if (link.blur != null) locked() else ({ show(SliderWindow(this, "Background blur", s.bgBlur, FirePictureSpec.BLUR_MAX, 1, "") { v -> change { it.copy(bgBlur = v) }; loadPicture() }) })) else null,
    ))
    val set = hasCombination
    val combination = SetPage("Combination", FireCardSpec(FireIcons.lock, "Combination", if (set) "Your buttons unlock" else "Off"), listOfNotNull(
        if (!set) SetRow("set", "Set a combination", "Four to eight presses of the D-pad, the four letters and L1, R1, L2, R2. Roost asks for them after you held a button.", if (canEnter) "Off" else "Needs a controller", locked = !canEnter, lock = false, head = "Combination", opens = canEnter) { show(CombinationWindow(this, CombinationWindow.Job.SET)) }
        else SetRow("change", "Change the combination", "Asks for the old one first, then twice for the new one.", if (canEnter) "On" else "On. Needs a controller", locked = !canEnter, lock = false, head = "Combination", opens = canEnter) { show(CombinationWindow(this, CombinationWindow.Job.CHANGE)) },
        if (set) SetRow("drop", "Remove the combination", if (device.pad()) "Asks for it once more. After that, holding a button is enough." else "After that, holding “Hold to unlock” is enough.") { dropCombination() } else null,
        SetRow("limits", "No real security", "It keeps casual users out, and is no real security: your files are not encrypted by it, and a computer still reaches them.", "It keeps casual users out", head = "Good to know", read = true, opens = false),
        SetRow("forgot", "If you forget it", "After five wrong tries a clock starts. After ten minutes with the screen on, Roost unlocks and removes the combination.", "Roost opens after ten minutes", read = true, opens = false),
        SetRow("home", "Home and recent apps", "While Roost is locked, Home, recent apps and notifications do nothing, combination or not. The power menu always works, a restart frees all.", "They do nothing until you unlock", read = true, opens = false),
    ))
    val hearthRows = if (!link.there) listOf(SetRow("none", "Hearth is not on this device", "Hearth is the launcher of the Firelight family. With it on the device, Roost can take over its look, buttons and volume.", "Roost works without it", head = "Hearth", read = true, opens = false)) else listOf(
        flip("match", "Match Hearth", "Look and volume from Hearth", "While this is on, theme, accent colour, sound volume and background blur are set in Hearth. Roost’s own choices stay saved.", s.matchHearth, "Hearth") { v -> change { it.copy(matchHearth = v) }; link.applySound(); loadPicture() },
        flip("layout", "Use Hearth’s button layout", "The same button confirms in both", "The button that confirms in Hearth confirms here too, with the letter that is printed on it.", s.hearthButtons) { v -> change { it.copy(hearthButtons = v) } },
    )
    val hearthPage = SetPage("Hearth", FireCardSpec(FireIcons.home, "Hearth", if (link.there) "Look and buttons" else "Not on this device", mark = FireApp.Hearth), hearthRows)
    val look = SetPage("Look and sound", null, THEMES.mapIndexed { i, t -> SetRow("theme:$i", t, if (byHearth) fromHearth("Match Hearth", "the theme comes") else FireTheme.entries[i].about, FireTheme.entries[i].sub, locked = byHearth, head = if (i > 0) null else if (byHearth) "Theme · Set in Hearth" else "Theme", opens = false, ember = t == themeNow, press = if (byHearth) locked() else ({ change { it.copy(theme = t) } })) } + listOf(
        SetRow("accent", "Accent colour", if (byHearth) fromHearth("Match Hearth", "the colour comes") else "The colour of embers, bars and main buttons. Flare comes with grey surfaces.", locked = byHearth, press = if (byHearth) locked() else ({})),
        flip("sounds", FireSettingWords.SOUNDS, FireSettingWords.SOUNDS_SUB, "The small sounds of the focus, buttons and messages, and the one when the power button turns the screen off. Hearth and your games keep theirs.", s.sounds, "Sound and feel") { v -> change { it.copy(sounds = v) }; link.applySound() },
        SetRow("volume", FireSettingWords.VOLUME, if (volume != null) fromHearth("Match Hearth", "the volume comes") else "How loud the interface sounds are, on top of Android’s media volume.", FireSettingWords.VOLUME_SUB, value = if (volume != null) "Set in Hearth" else "${s.soundVolume}%", locked = volume != null, press = if (volume != null) locked() else ({ show(SliderWindow(this, FireSettingWords.VOLUME, s.soundVolume) { v -> change { it.copy(soundVolume = v) }; link.applySound() }) })),
        flip("vibration", FireSettingWords.VIBRATION, FireSettingWords.VIBRATION_SUB, "A tiny tap when the focus moves with a controller, on devices that can do it.", s.vibration) { v -> change { it.copy(vibration = v) } },
        flip("anim", FireSettingWords.ANIMATIONS, FireSettingWords.ANIMATIONS_SUB, "Without them everything changes at once and nothing glides. Android’s own “Remove animations” does the same.", s.animations) { v -> change { it.copy(animations = v) } },
    ))
    val controls = SetPage("Controls", null, listOf(
        SetRow("pad", "Controller", "Shows button hints or touch buttons on a narrow screen. On a wide screen the hints always stay.", "Shows button hints or touch buttons", value = listOf("Auto", "On", "Off")[s.controller.coerceIn(0, 2)], head = "Buttons") { show(Choose(this, "Controller", listOf("Auto", "On", "Off"), s.controller) { i -> change { it.copy(controller = i) } }) },
        SetRow("buttons", FireSettingWords.LAYOUT, if (hearthSetsButtons) fromHearth("Use Hearth’s button layout", "the buttons come") else "Which button confirms. The other one goes back. The letters are those printed on your buttons.", FireSettingWords.LAYOUT_SUB, value = if (hearthSetsButtons) "Set in Hearth" else letters.value, locked = hearthSetsButtons, press = if (hearthSetsButtons) locked() else ({ val a = letters; val both = listOf(a.printed("A") to false, a.printed("B") to true).sortedBy { it.first }; show(Choose(this, FireSettingWords.LAYOUT, both.map { "${it.first} confirms" }, both.indexOfFirst { it.second == s.confirmIsB }) { i -> val b = both[i]; change { it.copy(confirmIsB = b.second, confirmLetter = if (it.confirmLetter.isEmpty()) "" else b.first) } }) })),
        SetRow("learn", FireSettingWords.LEARN, if (hearthSetsButtons) fromHearth("Use Hearth’s button layout", "the buttons come") else "Press the button you want to confirm with, then say which letter is printed on it.", if (hearthSetsButtons) null else FireSettingWords.LEARN_SUB, locked = hearthSetsButtons, press = if (hearthSetsButtons) locked() else ({ show(LearnWindow(this)) })),
        SetRow("letter", FireSettingWords.LETTER, if (hearthSetsButtons && s.hearthLetter.isNotEmpty()) fromHearth("Use Hearth’s button layout", "the letter comes") else "The letter printed on the button that confirms. Every hint then shows what you see on your controller.", FireSettingWords.LETTER_SUB, value = if (hearthSetsButtons && s.hearthLetter.isNotEmpty()) "Set in Hearth" else letters.confirm, locked = hearthSetsButtons && s.hearthLetter.isNotEmpty(), press = if (hearthSetsButtons && s.hearthLetter.isNotEmpty()) locked() else ({ askLetter() })),
    ))
    fun allowed(b: Boolean) = if (b) "Allowed" else "Not allowed"
    fun toAndroid(b: Boolean) = if (b) null else "Allow in Android settings"
    val system = SetPage("System", null, listOf(
        SetRow("update", "", updates.state.about, head = "Updates") { updates.pressed() },
        flip("auto", FireUpdateWords.AUTOMATIC, FireUpdateWords.AUTOMATIC_SUB, "When you open Roost and it has not looked for a day. A message says when there is something new.", s.autoUpdate) { v -> change { it.copy(autoUpdate = v) } },
        flip("tests", FireUpdateWords.TEST_VERSIONS, FireUpdateWords.TEST_VERSIONS_SUB, "Test versions come earlier and may still have faults.", s.tests) { v -> change { it.copy(prerelease = v) } },
        SetRow("changes", FireSettingWords.CHANGED, "What is new in the version that is installed.", FireSettingWords.CHANGED_SUB) { changesText()?.let { show(ChangesWindow(this, it)) } },
        SetRow("root", "Root access", "For Android’s lockscreen, to keep Home still, to start Roost again when the device stopped it, to see which app is open and why the screen went off. Nothing else.", if (grants.root == false) "Allow in Magisk" else null, value = when (grants.root) { true -> "Allowed"; false -> "Not allowed"; null -> "Not asked yet" }, head = "Access", ember = grants.root == true) { allow(grants.root == true, "Let Roost use root?", "Without it Roost can’t take the place of Android’s lockscreen. Magisk asks you once.") { askRoot(true) { r -> if (!r) say("No root access. Allow Roost in Magisk", false) else say("Root access is there") } } },
        SetRow("over", "Display over other apps", "Lets the lockscreen come up when the screen goes off. Android asks on its own page.", toAndroid(grants.overlay), value = allowed(grants.overlay), ember = grants.overlay) { allow(grants.overlay, "Let Roost show over other apps?", "Then your lockscreen is there as soon as the screen goes off. Android asks on its own page.") { device.askOverlay() } },
        SetRow("notes", "Notifications", "Roost tells you when it turned itself off, and why. Android also shows one while Roost is on.", toAndroid(grants.notes), value = allowed(grants.notes), ember = grants.notes) { allow(grants.notes, "Let Roost send notifications?", "It tells you when it turned itself off, and why.") { device.askNotifications() } },
        SetRow("install", "Install apps", "Only for new versions of Roost. Android still asks before each one.", toAndroid(grants.install), value = allowed(grants.install), ember = grants.install) { askInstall() },
        SetRow("tour", "Show the tour", "Five short steps: how to unlock, and what is where.", head = "Help") { goHome(); startTour() },
        SetRow("setup", FireSettingWords.SETUP, "Nothing gets lost: everything you set stays until you change it.", FireSettingWords.SETUP_SUB) { goHome(); open(SetupScreen(this)) },
        SetRow("log", "Copy the log", "When Roost turned on, off, blocked and freed. It stays on the device until you paste it. Your combination is never in it.", opens = false) { device.copyText("Roost", "Roost $version\n" + keeper.log()); say("Copied") },
        SetRow("about", FireAboutWords.about(FireApp.Roost), "What Roost is, who made it and which licence it has.", FireAboutWords.version(version), head = "About") { show(AboutWindow(this)) },
        SetRow("source", FireAboutWords.SOURCE, "Everything Roost is made of is open for everyone to read and to change. The page opens in your browser.", "github.com/" + BuildConfig.GITHUB_REPO) { device.openPage("https://github.com/${BuildConfig.GITHUB_REPO}") },
        SetRow("licences", FireAboutWords.LICENCES, "Roost is free software under the GPL 3.0. Here are its text and the names of everything it is built with.", FireAboutWords.LICENCES_SUB) { val l = licences(); if (l.isNotEmpty()) open(LicencesScreen(this, l)) },
    ))
    return listOf(lock, combination, hearthPage, look, controls, system)
}
/** The four themes, with the words of every app. */
val THEMES = FireTheme.entries.map { it.word }

/** After learning the button, or by itself: the letter printed on it. */
fun App.askLetter(then: () -> Unit = {}) = show(Choose(this, "Which letter is on that button?", listOf("A", "B"), if (letters.confirm == "B") 1 else 0) { i -> change { it.copy(confirmLetter = if (i == 0) "A" else "B") }; say("Confirm button set"); then() })

class LearnWindow(app: App, private val then: () -> Unit = {}) : Window(app, "") {
    // A and B are both the answer: "Cancel" has no focus and works by touch, and Start cancels with a controller
    override val hints get() = emptyList<Hint>()
    init { app.learning = { b -> app.learning = null; app.close(this); app.change { it.copy(confirmIsB = b, confirmLetter = "", hearthButtons = false) }; app.askLetter(then) } }
    override fun exists(id: String) = false; override fun home() = ""
    override fun press(id: String) {}
    override fun move(dir: Btn) = false
    override fun button(b: Btn): Boolean { if (b != Btn.START) return false; app.sounds.back(); return back() }
    override fun back(): Boolean { app.learning = null; app.close(this); return true }
    @Composable override fun Draw() = Card("Press the button you use to confirm", "Then choose the letter on it.") { FireButton("Cancel", app.pal, false, Modifier.tapOnly(app) { app.sounds.back(); back() }, FireButtonStyle.Quiet, animate = app.animate) }
}

/**
 * The twelve colours, two rows of six, 38 with 7 round them: with the focus that is a cream ring with the accent's thin edge. Their names are
 * "acc:0" to "acc:11". [locked]: Hearth sets the colour, so only the one with the focus is at full strength.
 */
@Composable
fun Swatches(layer: Layer, gap: Dp = 3.dp, locked: Boolean = false) { val app = layer.app; Dots(app, app.accent, gap) { i -> val lit = layer.lit("acc:$i"); Modifier.alpha(if (locked && !lit) FireSpec.LOCKED_ALPHA else 1f).item(layer, "acc:$i", Accents.names[i]).fireFocus(lit, FireFocusKind.Grow, 26.dp, app.pal, app.animate).fireFocusFill(lit, app.pal, CircleShape, app.animate) } }
@Composable
private fun Dots(app: App, on: Int, gap: Dp, m: @Composable (Int) -> Modifier) = Column(verticalArrangement = Arrangement.spacedBy(1.dp)) { Accents.colors.chunked(6).forEachIndexed { r, l -> Row(horizontalArrangement = Arrangement.spacedBy(gap)) { l.forEachIndexed { c, col -> val i = r * 6 + c
    Box(m(i).size(52.dp).padding(7.dp).background(col, CircleShape), contentAlignment = Alignment.Center) { if (i == on) FireIcon(FireIcons.check, app.pal.onAccent, size = 18.dp, stroke = 3f) } } } } }
/** The window for a value. [most] and [step] as the setting has them: 100 by 5 with [unit] "%", or 30 by 1. It is set while it moves; only "Done" keeps it. */
class SliderWindow(app: App, private val title: String, private val was: Int, private val most: Int = 100, private val step: Int = 5, private val unit: String = "%", private val set: (Int) -> Unit) : Window(app, "bar") {
    var v by mutableIntStateOf(was); private set
    override val hints get() = fireSliderHints(focus.at == "bar").map { when (it.key) { "A" -> Hint(Btn.A, it.label); "B" -> Hint(Btn.B, it.label); else -> Hint(Btn.LEFT, it.label, key = it.key) } }
    override fun exists(id: String) = id == "bar" || id == "no" || id == "ok"; override fun home() = "bar"
    override fun press(id: String) { if (id == "no") { app.sounds.back(); back() } else app.close(this) }
    /** Cancel, B and a tap beside the window: the old value comes back. */
    override fun back(): Boolean { to(was); app.close(this); return true }
    private fun to(n: Int) { if (n != v) { v = n; set(n) } }
    override fun move(dir: Btn): Boolean { settle(); if (focus.at == "bar" && (dir == Btn.LEFT || dir == Btn.RIGHT)) { val n = (v + if (dir == Btn.LEFT) -step else step).coerceIn(0, most); if (n == v) return false; to(n); return true }; return super.move(dir) }
    @Composable override fun Draw() = Middle { FireSliderDialog(title, v, 0, most, step, fireSliderWord(v, unit), app.pal, barFocused = lit("bar"), cancelFocused = lit("no"), doneFocused = lit("ok"),
        barModifier = Modifier.stands(this, "bar"), cancelModifier = Modifier.item(this, "no", "Cancel"), doneModifier = Modifier.item(this, "ok", "Done"), animate = app.animate,
        // a finger makes no steps one could hear: one sound when it lets go, at the new volume
        onSlide = { app.touched = true; focus.at = "bar"; to(it) }, onLetGo = { app.sounds.move() }) }
}
/** "About Roost": what it is, whose it is and its licence. It is based on no other app. On a screen too low for all of it up and down scroll. */
class AboutWindow(app: App) : Window(app, "ok") {
    private val scroll = ScrollState(0); override val hints get() = listOf(Hint(Btn.A, "Close"))
    override fun exists(id: String) = id == "ok"; override fun home() = "ok"; override fun press(id: String) { app.sounds.back(); app.close(this) }
    override fun move(dir: Btn) = when (dir) { Btn.UP -> scroll.by(-120f); Btn.DOWN -> scroll.by(120f); else -> false }
    @Composable override fun Draw() = Middle { FireAboutDialog(FireApp.Roost, app.version, "A calm lockscreen for rooted handhelds.", app.pal, scroll = scroll) { Pill(this@AboutWindow, "ok", "Close", style = FireButtonStyle.Quiet) } }
}

/** One licence on a page of its own, where there is no room for its text beside the list. Up and down, L1 and R1 scroll it. */
@Stable
class LicencePage(app: App, private val l: FireLicence) : Layer(app, "back") {
    private val scroll = ScrollState(0); override val hints get() = listOf(Hint(Btn.L1, "Scroll", Btn.R1), Hint(Btn.B, "Back"))
    override fun exists(id: String) = id == "back"; override fun home() = "back"
    override fun press(id: String) { app.sounds.back(); app.close(this) }
    override fun move(dir: Btn) = when (dir) { Btn.UP -> scroll.by(-160f); Btn.DOWN -> scroll.by(160f); else -> false }
    override fun button(b: Btn) = when (b) { Btn.L1 -> scroll.by(-500f); Btn.R1 -> scroll.by(500f); else -> false }
    @Composable override fun Draw() = Column(Modifier.fillMaxSize().then(if (app.upright) Modifier else Modifier.fireClearOfCamera())) { Strip()
        FireLicencePage(l, app.pal, Modifier.weight(1f), app.side, app.animate, { Clock() }, hintsOf(this@LicencePage), scroll, { app.touch { app.sounds.back(); app.close(this@LicencePage) } }, lit("back"), Modifier.item(this@LicencePage, "back"), bar = app.showsHints) }
}

/** Every licence of what Roost is built with: the list, and beside it the text of the one with the focus. Where there is no room, a row opens it. */
@Stable
class LicencesScreen(app: App, private val l: List<FireLicence>) : Layer(app, "l:0") {
    private var text by mutableStateOf(ScrollState(0)); private var shown by mutableIntStateOf(0)
    override fun exists(id: String) = id == "back" || id.startsWith("l:") && id.drop(2).toInt() in l.indices; override fun home() = "l:0"
    override val hints get() = if (app.licencesNarrow) listOfNotNull(if (focus.at == "back") null else Hint(Btn.A, "Open"), Hint(Btn.B, "Back")) else listOf(Hint(Btn.L1, "Scroll", Btn.R1), Hint(Btn.B, "Back"))
    override fun press(id: String) { if (id == "back") { app.sounds.back(); app.close(this) } else { sync(); if (app.licencesNarrow) app.open(LicencePage(app, l[shown])) } }
    private fun sync() { val i = focus.at.removePrefix("l:").toIntOrNull() ?: return; if (i != shown) { shown = i; text = ScrollState(0) } }
    override fun move(dir: Btn): Boolean { settle(); val i = focus.at.removePrefix("l:").toIntOrNull(); if (dir != Btn.UP && dir != Btn.DOWN) return false
        if (i == null) { if (dir != Btn.DOWN) return false; focus.at = "l:0" } else { val n = i + if (dir == Btn.UP) -1 else 1; if (n > l.lastIndex) return false; focus.at = if (n < 0) "back" else "l:$n" }; sync(); return true }
    override fun button(b: Btn) = if (app.licencesNarrow) false else when (b) { Btn.L1 -> text.by(-500f); Btn.R1 -> text.by(500f); else -> false }
    private fun row(i: Int): Modifier = Modifier.follow(this, "l:$i").item(this, "l:$i", l[i].name)
    @Composable override fun Draw() = Column(Modifier.fillMaxSize().then(if (app.upright) Modifier else Modifier.fireClearOfCamera())) { Strip()
        FireLicences(FireApp.Roost, l, shown, app.pal, Modifier.weight(1f), app.side, app.animate, { Clock() }, { row(it) }, hintsOf(this@LicencesScreen), "Settings", text, { app.touch { app.sounds.back(); app.close(this@LicencesScreen) } }, lit("back"), Modifier.item(this@LicencesScreen, "back"), bar = app.showsHints, narrow = app.licencesNarrow) }
}

/** The first page: Roost has no other. The focus stands on the card of the page that was open last. */
@Stable
class SettingsHome(app: App) : Layer(app, "card:${app.lastPage}") {
    private val grid = ScrollState(0)
    override fun exists(id: String) = id.startsWith("card:") && id.drop(5).toInt() in 0..5; override fun home() = "card:${app.lastPage}"
    override val hints get() = listOf(Hint(Btn.A, "Open"), Hint(Btn.L1, "Page", Btn.R1), Hint(Btn.B, "Back"))
    override fun press(id: String) = app.open(SettingsPage(app, id.drop(5).toInt()))
    override val leaves get() = true
    override fun back(): Boolean { app.device.leave(); return true }
    override fun button(b: Btn): Boolean { if (b != Btn.L1 && b != Btn.R1) return false; app.open(SettingsPage(app, app.lastPage)); return true }
    /** The kit's cards in the kit's grid. Roost opens on its settings, so its logo stands in the header in place of a button back, which the kit's own page has no room for. */
    @Composable override fun Draw() { val pal = app.pal; val cards = app.settingsPages().take(3).map { it.card!! } + FireSettingsBottomRow.map { if (it.title == "System" && app.updates.state.available != null) it.copy(badge = "Update") else it }
        // on a tour the card with the focus only comes just into view: so there is the most room above it for the tour's card
        val tour = app.overlays.lastOrNull() is Tour; val d = LocalDensity.current
        Column(Modifier.fillMaxSize().then(if (app.upright) Modifier else Modifier.fireClearOfCamera())) { Strip()
            FireHeader(side = app.side, right = { Clock() }) { FireBrand(FireApp.Roost, "Settings", pal) }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) { val columns = if (maxWidth >= FireSettingsHomeSpec.WIDE) 3 else 2
                val high = fireCardHeight(cards, (maxWidth - app.side * 2 - FireSpec.GAP * (columns - 1)) / columns)
                LaunchedEffect(focus.at, grid.maxValue, tour, columns, high) { val i = focus.at.drop(5).toIntOrNull() ?: return@LaunchedEffect; val r = i / columns
                    val to = if (tour) with(d) { (FireSpec.EDGE * 2 + high * (r + 1) + FireSpec.GAP * r).roundToPx() - grid.viewportSize }.coerceIn(0, grid.maxValue) else if (r == 0) 0 else if (r == cards.lastIndex / columns) grid.maxValue else grid.maxValue / 2; if (app.animate) grid.animateScrollTo(to) else grid.scrollTo(to) }
                Column(Modifier.fillMaxSize().fireBarFade().verticalScroll(grid).padding(horizontal = app.side, vertical = FireSpec.EDGE), Arrangement.spacedBy(FireSpec.GAP)) {
                    cards.chunked(columns).forEachIndexed { r, row -> Row(Modifier.fillMaxWidth().height(high), Arrangement.spacedBy(FireSpec.GAP)) {
                        row.forEachIndexed { c, x -> val id = "card:${r * columns + c}"; FireCard(x, pal, lit(id), Modifier.item(this@SettingsHome, id).weight(1f).fillMaxSize(), app.animate) } } } } }
            if (app.showsHints) HintBar(this@SettingsHome, hintsOf(this@SettingsHome)) } }
}

@Stable
class SettingsPage(app: App, start: Int) : Layer(app, "") {
    var page by mutableIntStateOf(start); private set
    private var scroll by mutableStateOf(ScrollState(0)); private val now get() = app.settingsPages()[page]
    init { focus.at = home(); app.opened(page) }
    override fun exists(id: String) = id == "back" || id.startsWith("acc:") && stops.contains("accent") && id.drop(4).toInt() in Accents.colors.indices || id in stops; override fun home() = now.rows.first().id
    /** The rows the focus stops at. The colours are no row of their own: they stand open on the page, each with the focus for itself. */
    private val stops get() = now.rows.map { it.id }
    private val spot get() = if (focus.at.startsWith("acc:")) "accent" else focus.at
    val current: SetRow? get() = now.rows.firstOrNull { it.id == spot }
    override val hints get() = listOfNotNull(if (dead(focus.at)) null else Hint(Btn.A, "Select"), Hint(Btn.L1, "Page", Btn.R1), Hint(Btn.B, "Back"))
    /** What Hearth sets, what needs something that isn't there, and what is only read: A does nothing there. */
    override fun dead(id: String) = id != "back" && now.rows.firstOrNull { it.id == if (id.startsWith("acc:")) "accent" else id }?.let { it.locked || it.read } == true
    /** A finger on what Hearth sets is told where to change it. */
    override fun tapped(id: String) { now.rows.firstOrNull { it.id == if (id.startsWith("acc:")) "accent" else id }?.takeIf { it.lock }?.press?.invoke() }
    override fun press(id: String) { if (id == "back") { app.sounds.back(); app.close(this) } else if (id.startsWith("acc:") && !dead(id)) app.change { it.copy(accent = id.drop(4).toInt()) } else current?.press?.invoke() }
    private fun turn(p: Int) { page = p; app.opened(p); scroll = ScrollState(0); focus.at = home() }
    override fun button(b: Btn): Boolean { if (b != Btn.L1 && b != Btn.R1) return false; turn((page + if (b == Btn.L1) -1 else 1).mod(6)); return true }
    override fun move(dir: Btn): Boolean { settle(); val l = stops; val up = dir == Btn.UP
        if (focus.at.startsWith("acc:")) { val c = focus.at.drop(4).toInt(); val n = when (dir) { Btn.LEFT -> if (c % 6 == 0) return false else c - 1; Btn.RIGHT -> if (c % 6 == 5) return false else c + 1; Btn.UP -> c - 6; else -> c + 6 }; if (n in Accents.colors.indices) { focus.at = "acc:$n"; return true } }
        if (dir != Btn.UP && dir != Btn.DOWN) return false
        val i = l.indexOf(spot); if (up && i == 0) { focus.at = "back"; return true }; val n = i + if (up) -1 else 1; if (n !in l.indices) return false
        focus.at = if (l[n] == "accent") "acc:" + (app.accent.let { a -> if (up) a % 6 + 6 else a % 6 }) else l[n]; return true }

    @Composable override fun Draw() { val pal = app.pal; val pages = app.settingsPages(); val p = pages[page]; val size = LocalSize.current; val places = remember(page) { HashMap<String, Pair<Float, Float>>() }; val air = with(LocalDensity.current) { FireSpec.LIST_AIR.toPx() }; val sc = scroll
        val i = p.rows.indexOfFirst { it.id == spot }
        LaunchedEffect(i, page, sc.maxValue) { if (i < 0) return@LaunchedEffect; if (i == 0) { if (app.animate) sc.animateScrollTo(0) else sc.scrollTo(0) } else if (i == p.rows.lastIndex) { if (app.animate) sc.animateScrollTo(sc.maxValue) else sc.scrollTo(sc.maxValue) } else { val (y, h) = places[spot] ?: return@LaunchedEffect; val d = fireAirScroll(y - sc.value, h, sc.viewportSize.toFloat(), air); if (app.animate) sc.animateScrollBy(d) else sc.scrollBy(d) } }
        Column(Modifier.fillMaxSize().then(if (app.upright) Modifier else Modifier.fireClearOfCamera())) { Strip()
            FireSettingsPage(FireApp.Roost, "Roost", p.name, pages.take(3).map { FireTab(it.name) } + FireTab("", separator = true) + pages.drop(3).map { FireTab(it.name) }, fireSettingsTabIndex(page), pal, Modifier.weight(1f), side = app.side, animate = app.animate, headerRight = { Clock() }, hints = hintsOf(this@SettingsPage), tabModifier = { k -> if (k == 3) Modifier else Modifier.tapOnly(app) { app.sounds.tab(); turn(if (k > 3) k - 1 else k) } }, onBack = { app.touch { app.sounds.back(); app.close(this@SettingsPage) } }, backFocused = lit("back"), backModifier = Modifier.item(this@SettingsPage, "back"), listState = sc,
                keys = app.showsHints, onL1 = { app.press(Btn.L1); app.touched = true }, onR1 = { app.press(Btn.R1); app.touched = true }, bar = app.showsHints, about = if (size.width >= ABOUT_FROM && size.height >= ABOUT_HIGH) ({ Beside(p.rows.getOrNull(i), p.rows[0], app, Modifier.testTag("about")) }) else null) {
                p.rows.forEach { r -> if (r.id == "accent") { Column(Modifier.placed("accent", places)) { FireSettingGroup("Accent colour · " + if (r.locked) "Set in Hearth" else Accents.words(focus.at.removePrefix("acc:").toIntOrNull() ?: app.accent), pal, lock = r.locked)
                        Box(Modifier.padding(start = 10.dp, top = 3.dp, bottom = 6.dp)) { Swatches(this@SettingsPage, 2.dp, r.locked) } }; return@forEach }
                    if (r.head != null) FireSettingGroup(r.head, pal); val lit = lit(r.id); val m = Modifier.placed(r.id, places).item(this@SettingsPage, r.id)
                    if (r.id == "update") FireUpdateRow(app.updates.state, pal, lit, m, app.animate) else FireSettingRow(r.title, pal, lit, m, sub = r.sub, ember = r.ember, animate = app.animate, locked = r.locked, lock = r.lock, onLockedTap = { app.finger(this@SettingsPage, r.id) }) { if (r.on != null) FireSwitch(r.on, pal, onFocusFill = lit) else FireSettingValue(r.value.orEmpty(), pal, lit, opens = r.opens && !r.locked, animate = app.animate) } } }
        } }
}
private fun Modifier.placed(id: String, into: HashMap<String, Pair<Float, Float>>) = this.onPlaced { into[id] = it.positionInParent().y to it.size.height.toFloat() }
/** For a finger only: the controller never comes here. */
fun Modifier.tapOnly(app: App, f: () -> Unit): Modifier = this.focusProperties { canFocus = false }.clickable(null, indication = null) { app.touch(f) }
/** From this size on a settings page shows the panel "About this setting" at its right. */
val ABOUT_FROM = 760.dp; val ABOUT_HIGH = 400.dp
/** What stands beside the rows: the preview of the theme that has the focus, unless Hearth sets it, and else "About this setting". [first] is shown while the focus is on no row. */
@Composable private fun Beside(r: SetRow?, first: SetRow, app: App, m: Modifier) { val t = if (r == null || r.locked) null else r.id.removePrefix("theme:").toIntOrNull()
    if (t != null) FireThemePanel(FireApp.Roost, FireTheme.entries[t], Accents.colors[app.accent], app.pal, m) else About(r ?: first, app, m) }
@Composable fun About(r: SetRow, app: App, m: Modifier = Modifier) = FireAboutPanel(r.title.ifEmpty { app.updates.state.title }, r.about, app.pal, m)
