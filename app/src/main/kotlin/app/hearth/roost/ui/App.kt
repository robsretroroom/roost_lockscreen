package app.hearth.roost.ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import app.hearth.roost.BuildConfig
import app.hearth.roost.Device
import app.hearth.roost.Keeper
import app.hearth.roost.Settings
import app.hearth.roost.Store
import app.hearth.roost.firelight.*
import app.hearth.roost.guard.Off
import app.hearth.roost.guard.Place
import app.hearth.roost.guard.Refusal
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/** What Android allows Roost right now. [root] is null until it was asked for. */
data class Grants(val root: Boolean?, val overlay: Boolean, val notes: Boolean, val install: Boolean, val pin: Boolean) { val ready get() = root == true && overlay && !pin }

/** One message at the bottom. [ok]: a lit ember, a coal, or neither. */
data class Note(val text: String, val ok: Boolean?)

val LocalApp = staticCompositionLocalOf<App> { error("no app") }

/** Everything Roost's own screens know: its settings, its pages and what it is doing. The lockscreen takes its look from here too. */
@Stable
class App(val device: Device, private val store: Store, dir: File, val keeper: Keeper, val io: CoroutineDispatcher = Dispatchers.IO, val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate), val sounds: Sounds = Sounds(), val wallpaper: app.hearth.roost.Wallpaper = app.hearth.roost.Wallpaper(File(dir, "wallpaper"))) {
    var s by mutableStateOf(store.load())
        private set
    /** The screens, the one that shows last; and what lies over it: dialogs and the tour. */
    val stack = mutableStateListOf<Layer>()
    val overlays = mutableStateListOf<Layer>()
    val top: Layer? get() = overlays.lastOrNull() ?: stack.lastOrNull()
    val screen: Layer? get() = stack.lastOrNull()

    var note by mutableStateOf<Note?>(null); private set
    var splash by mutableStateOf(false)
    var afterSplash: (() -> Unit)? = null
    fun endSplash() { if (!splash) return; splash = false; sounds.stopSplash(); val f = afterSplash; afterSplash = null; f?.invoke() }
    var grants by mutableStateOf(look(null)); private set
    private fun look(root: Boolean?) = Grants(root, device.hasOverlay(), device.hasNotifications(), device.hasInstall(), device.hasPin())
    /** Roost's lockscreen, and why it is off when it turned itself off. */
    var guard by mutableStateOf(keeper.state); private set
    /** Goes up when the combination was set or removed. */
    var combined by mutableIntStateOf(0); private set
    fun combinationChanged() { combined++; change { it.copy(wrong = 0, forgottenLeft = app.hearth.roost.LockModel.FORGOTTEN_MS) } }
    val hasCombination: Boolean get() { combined; return keeper.combination.set }

    /** Roost's own window is on the screen. While it isn't, messages wait: nothing of Roost's sounds over a game or another app. The lockscreen has messages of its own. */
    var front by mutableStateOf(true); private set
    private val waiting = ArrayDeque<Pair<Note, Boolean>>(); private var chimes = false
    fun onScreen(yes: Boolean) { front = yes; if (yes) next() }
    /** What waited, one after the other. News without a message of its own only chimes, and never beside one that does. */
    private fun next() { val w = waiting.removeFirstOrNull(); if (w != null) { chimes = false; put(w.first, w.second, true) } else if (chimes) { chimes = false; sounds.message() } }
    /** The chime for news that stands in a row or a window: an answer about updates, a download that is finished. */
    fun chime() { if (front) sounds.message() else chimes = true }
    /** Nothing is in the way of a message that comes by itself. */
    val free: Boolean get() = front && note == null && overlays.isEmpty() && !splash && s.tourDone && screen !is SetupScreen && screen !is CrashScreen

    /** Roost is on screen again: something may have changed while it was away. */
    fun back() { grants = look(grants.root); guard = keeper.state; if (grants.root != null || s.setupDone) askRoot(false); (screen as? SetupScreen)?.look(); updates.clear(); updates.goOn(); if (s.setupDone) { tourWhenNew(); updates.automatic() }; top?.settle() }
    fun askRoot(ask: Boolean, then: (Boolean) -> Unit = {}) = keeper.root(ask) { r -> grants = look(r); (screen as? SetupScreen)?.look(); top?.settle(); then(r) }

    var narrow by mutableStateOf(false); var upright by mutableStateOf(false)
    /** The last thing used was a finger. */
    var touched by mutableStateOf(false)
    /** While the confirm button is learned, the next press goes here: true for the button Android calls B. */
    var learning by mutableStateOf<((Boolean) -> Unit)?>(null)
    /** While a combination is entered every button goes here by its place; null stands for Start, which finishes. */
    var entering by mutableStateOf<((Place?) -> Unit)?>(null)
    /** And here when it is let go. */
    var letGo: ((Place) -> Unit)? = null
    /** No room for a licence's text beside the list. */
    var licencesNarrow by mutableStateOf(false)
    var systemDark by mutableStateOf(true)
    var stillAndroid by mutableStateOf(false)
    val animate get() = s.animations && !stillAndroid
    val controller get() = fireControllerInUse(FireControllerMode.entries[s.controller.coerceIn(0, 2)])
    val showsHints get() = !narrow || controller
    /** Whether a window over the page has its hints below it. The setup has none; only the combination needs them there too: its ring for holding B is in them. */
    val windowHints get() = showsHints && (screen !is SetupScreen || top is CombinationWindow)
    /** The setup's large buttons. They make room while the combination's hints stand in their place, so nothing ever lies on "Next". */
    val setupRow get() = screen is SetupScreen && !(windowHints && top is CombinationWindow)

    /** A combination can be entered here: without any controller nobody could. */
    val canEnter get() = controller || device.pad()
    /** There is a last game to speak of: Hearth is here and it is switched on. */
    val plays get() = link.there && s.lastGame

    val link = HearthLink(this)
    /** The wallpaper, blurred and ready to draw. */
    var picture by mutableStateOf<android.graphics.Bitmap?>(null); private set
    fun loadPicture() { artSoon(); val n = s.wallpaper; val l = blur; if (n.isEmpty()) { picture = null; return }; work({ wallpaper.picture(n, l) }) { p -> if (s.wallpaper == n && blur == l) picture = p } }
    /** The blur of the wallpaper: Hearth's while Roost matches it and Hearth hands it over, else Roost's own. */
    val blur: Int get() = link.blur ?: s.bgBlur
    fun chooseWallpaper() = device.pickImage { i -> work({ i?.let { wallpaper.take(it, device.now()) } }) { n -> if (n == null) say("That image can’t be read. Choose another one", false) else useWallpaper(n) } }
    /** "Artwork of the last game", which comes before the wallpaper. */
    val artwork: app.hearth.roost.Artwork = app.hearth.roost.Artwork(File(dir, "artwork"), wallpaper.decode, device::lastArt, device::openArt, { s.lastArt }, { s.hearthBlur.takeIf { it >= 0 && s.matchHearth } ?: s.bgBlur }, { f, then -> work(f, then) }, { t -> scope.launch { keeper.note(t) } })
    // (its blur is the one Hearth named last, also before Hearth has answered after a start: or the copy would be made twice)
    /** It is switched on, and Hearth is there. */
    val showsArt get() = s.lastArt && link.there
    fun useArt(on: Boolean) { change { it.copy(lastArt = on) }; if (on) artwork.ask() else artwork.off() }
    /** The blur may still be moving: the copy is made once it stands still. */
    private fun artSoon() { if (!s.lastArt) return; soon?.cancel(); soon = later(500) { artwork.ask() } }
    private var soon: Job? = null
    fun useWallpaper(n: String) { change { it.copy(wallpaper = n) }; loadPicture(); work({ wallpaper.keepOnly(n) }) {}; say(if (n.isEmpty()) "Image removed" else if (showsArt) "Image saved. It shows when a game has no artwork" else "Your lockscreen has a new picture") }
    val updates = Updates(this, File(dir, "updates"))

    // one after the other: the newest settings are the ones that stay
    private val saving = Mutex()
    fun change(f: (Settings) -> Settings) { val n = f(s); if (n != s) { s = n; scope.launch { saving.withLock { withContext(io) { store.save(s) } } } } }
    fun <T> work(block: () -> T, then: (T) -> Unit): Job = scope.launch { val r = withContext(io) { block() }; then(r) }
    fun later(ms: Long, f: () -> Unit) = scope.launch { delay(ms); f() }

    // ---- look ----

    val following get() = s.matchHearth && s.hearthTheme.isNotEmpty() && link.there
    val pal: FirePal by derivedStateOf {
        val mode = if (following) fireModeOf(s.hearthTheme, systemDark) else when (s.theme) { "Light" -> FireMode.Light; "AMOLED" -> FireMode.Amoled; "Follow system" -> if (systemDark) FireMode.Dark else FireMode.Light; else -> FireMode.Dark }
        // the accent is always from Roost's own list, also when Hearth named it: so it is made darker for Light here, once
        firePal(mode, fireAccent(mode, Accents.colors[accent]))
    }
    val accent: Int get() = if (following) Accents.names.indexOf(s.hearthAccent).coerceAtLeast(0) else s.accent.coerceIn(0, Accents.colors.lastIndex)
    val hearthSetsButtons get() = s.hearthButtons && s.hearthConfirm.isNotEmpty() && link.there
    /** Which of [THEMES] is in use: the one chosen here, or what Hearth's looks like right now. */
    val themeNow: String get() = if (following) when (fireModeOf(s.hearthTheme, systemDark)) { FireMode.Light -> "Light"; FireMode.Amoled -> "AMOLED"; else -> "Dark" } else s.theme
    val letters: FireLetters get() {
        val b = if (hearthSetsButtons) s.hearthConfirm == "right" else s.confirmIsB
        val l = if (hearthSetsButtons && s.hearthLetter.isNotEmpty()) s.hearthLetter else s.confirmLetter
        return if (l.isEmpty()) FireLetters(b) else FireLetters.from(b, l)
    }
    /** The letter to show for a button. */
    fun letter(b: Btn): String { val l = letters; return when (b) { Btn.A -> l.confirm; Btn.B -> l.back; Btn.X -> l.printed(if (l.confirmIsB) "Y" else "X"); Btn.Y -> l.printed(if (l.confirmIsB) "X" else "Y"); Btn.START -> "Start"; Btn.SELECT -> "Select"; else -> b.name } }
    /** What a button of the controller does, by its place. */
    fun role(p: Place): Btn { val f = letters.confirmIsB; return when (p) { Place.SOUTH -> if (f) Btn.B else Btn.A; Place.EAST -> if (f) Btn.A else Btn.B; Place.WEST -> if (f) Btn.Y else Btn.X; Place.NORTH -> if (f) Btn.X else Btn.Y
        Place.UP -> Btn.UP; Place.DOWN -> Btn.DOWN; Place.LEFT -> Btn.LEFT; Place.RIGHT -> Btn.RIGHT; Place.L1 -> Btn.L1; Place.R1 -> Btn.R1; Place.L2 -> Btn.L2; Place.R2 -> Btn.R2 } }

    // ---- screens ----

    /** The settings page that was open last, whichever way led there. Only as long as Roost runs. */
    var lastPage by mutableIntStateOf(0); private set
    fun opened(page: Int) { lastPage = page; stack.forEach { if (it is SettingsHome) it.focus.at = it.home() } }

    fun open(l: Layer) { stack += l; l.settle() }
    fun show(l: Layer) { overlays += l; l.settle() }
    fun close(l: Layer) { overlays.remove(l); if (stack.size > 1) stack.remove(l); top?.settle() }
    fun closeAll() { overlays.clear(); top?.settle() }
    fun goHome() { overlays.clear(); while (stack.size > 1) stack.removeAt(stack.lastIndex); top?.settle() }

    /** A message at the bottom. One that says what to [todo] stays longer: whatever failed does, and it never shows the raw error, which goes into the log. */
    fun say(text: String, ok: Boolean? = true, todo: Boolean = ok == false) { val n = Note(text, ok); if (front) put(n, todo, ok != null || !sounds.pressing) else if (waiting.none { it.first == n }) waiting += n to todo }
    /** The chime is for news: one with an ember or a coal chimes, in place of the sound of the press. One without only explains a press, and is silent unless it comes by itself. */
    private fun put(n: Note, todo: Boolean, chime: Boolean) { note = n; if (chime) sounds.message(); later(if (todo) 5000 else FireMessageSpec.SHOW_MS) { if (note === n) { note = null; if (front) next() } } }

    // ---- buttons ----

    /** One press of [b]: what it does, and the one sound for it. */
    private var atEdge = false
    fun press(b: Btn, again: Boolean = false) {
        touched = false
        if (splash) { if (!again) endSplash(); return }
        val t = top ?: return
        if (b.isDir) { if (t.move(b)) { sounds.move(); if (s.vibration) device.vibrate(); atEdge = false } else { if (!again || !atEdge) sounds.edge(); atEdge = true }; return }
        if (again) return
        sounds.once {
            when (b) {
                Btn.A -> { t.settle(); if (!t.dead(t.focus.at)) { sounds.select(); t.press(t.focus.at) } }
                Btn.B -> { sounds.back(); t.back() }
                else -> if (t.button(b)) { if (b == Btn.L1 || b == Btn.R1) sounds.tab() else sounds.select() }
            }
            top?.settle()
        }
    }
    /** A finger did something: the same answer as from the controller. */
    fun touch(f: () -> Unit) { touched = true; sounds.once { sounds.select(); f(); top?.settle() } }

    /** A finger on something that can't be changed here. It makes no sound: what Hearth sets only says so. */
    fun finger(l: Layer, id: String) { touched = true; sounds.once { if (l.exists(id)) { l.focus.at = id; l.tapped(id) } } }

    // ---- the lockscreen ----

    init { wallpaper.failed = { keeper.note("An image couldn’t be read: ${it.javaClass.simpleName}") }; artwork.load(); loadPicture() }
    init { keeper.changed = { guard = keeper.state } }
    /** Turns Roost on or off, and says what is in the way. */
    fun turn(on: Boolean, then: (Boolean) -> Unit = {}) {
        if (!on) { keeper.off { guard = keeper.state; if (guard.owed) say("Android’s lockscreen isn’t back. Allow Roost in Magisk", false) else say("Roost is off. Android’s lockscreen is back as it was"); then(true) }; return }
        keeper.on { no -> guard = keeper.state; grants = look(if (no == Refusal.ROOT) false else if (no == null) true else grants.root)
            when (no) { null -> say("Roost is on"); Refusal.PIN -> show(pinQuestion()); Refusal.ROOT -> say("Roost needs root access. Allow it in Magisk", false); Refusal.OVERLAY -> say("Allow “Display over other apps” first", false); Refusal.LOCK -> say("Android kept its own lockscreen on. Try again", false) }
            then(no == null) }
    }
    /** Why it is off, when it turned itself off. */
    val whyOff: String? get() = Off.entries.firstOrNull { it.name == guard.why }?.words?.takeIf { it.isNotEmpty() && !guard.on }
    fun pinQuestion() = Question(this, "Android has a PIN", "Roost leaves a PIN, pattern or password alone and stays off while there is one. Remove it in Android’s settings if you want Roost instead.", listOf(Act("Not now"), Act("Open Android’s settings", main = true) { device.openSecurity() }))
    /** Without a controller nobody can enter the combination: then it goes without being asked for. */
    fun dropCombination() { if (device.pad()) show(CombinationWindow(this, CombinationWindow.Job.REMOVE)) else show(Question(this, "Remove the combination?", "There is no controller to enter it with. After that, holding “Hold to unlock” is enough.", listOf(Act("Cancel"), Act("Remove", main = true) { sounds.answered(); work({ keeper.combination.remove() }) { combinationChanged(); say("Combination removed") } }), start = 0)) }
    /** Says why before Android's own page opens. What is allowed already opens it at once. */
    fun allow(has: Boolean, title: String, why: String, ask: () -> Unit) { if (has) ask() else show(Question(this, title, why, listOf(Act("Not now"), Act("Continue", main = true, run = ask)))) }
    fun askInstall(before: () -> Unit = {}) = allow(device.hasInstall(), "Let Roost install apps?", "Android asks for it once, for new versions of Roost.") { before(); device.askInstall() }
    fun tryIt(then: () -> Unit = {}) { if (!grants.overlay) { say("Allow “Display over other apps” first", false); return }; keeper.tryNow { guard = keeper.state; then() } }

    /** [crash]: the report of the last time, when Roost crashed then. Its page comes first. */
    fun start(crash: String? = null) { if (stack.isEmpty()) { stack += SettingsHome(this); if (!s.setupDone) open(SetupScreen(this)); if (crash != null) open(CrashScreen(this, crash)) }; if (s.setupDone) { tourWhenNew(); updates.automatic() } }

    val version: String get() = BuildConfig.VERSION_NAME.removeSuffix("-debug")
}

/** The twelve accents every app of the family has, in the family's order. */
object Accents {
    val names = listOf("Amber", "Mint", "Blue", "Violet", "Pink", "Red", "Orange", "Yellow", "Lime", "Cyan", "Grey", "Flare")
    val colors = listOf(0xFFFFB454, 0xFF7CE0C3, 0xFF6AA9FF, 0xFFA58BFF, 0xFFFF7EB6, 0xFFFF6B6B, 0xFFFFA24D, 0xFFF2D14B, 0xFFA6E05A, 0xFF4DD6E8, 0xFFC8CDD6, 0xFFFF7A1F).map { androidx.compose.ui.graphics.Color(it) }
    /** What the heading over the colours says about colour [i]. */
    fun words(i: Int) = if (i == names.lastIndex) "Flare, with grey surfaces" else names[i]
}

/** One press, one sound: the one that says most. */
open class Sounds {
    private var best: FireSound? = null; private var inside = false; private var hushed = false
    /** A button or a finger is being answered right now. */
    val pressing get() = inside
    /** This press is answered by a message in a moment: its chime stands for both. */
    fun answered() { hushed = inside }
    protected open fun out(x: FireSound) = FireSounds.play(x)
    private fun weight(x: FireSound) = when (x) { FireSound.Select -> 1; FireSound.Back -> 2; FireSound.Tab -> 3; else -> 5 }
    private fun ask(x: FireSound) { val b = best; if (!inside) out(x) else if (b == null || weight(x) >= weight(b)) best = x }
    fun once(f: () -> Unit) { if (inside) { f(); return }; inside = true; best = null; hushed = false; try { f() } finally { inside = false; best?.let { if (!hushed || it == FireSound.Notify) out(it) }; best = null; hushed = false } }
    fun move() = out(FireSound.Move)
    fun edge() = out(FireSound.Edge)
    fun select() = ask(FireSound.Select)
    fun back() = ask(FireSound.Back)
    fun tab() = ask(FireSound.Tab)
    fun launch() = out(FireSound.Launch)
    fun message() { if (inside) ask(FireSound.Notify) else out(FireSound.Notify) }
    open fun splash() = out(FireSound.SplashRoost)
    open fun stopSplash() = FireSounds.stop(FireSound.SplashRoost)
}
