package app.hearth.roost.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.hearth.roost.firelight.*

/** The first start: four steps. Android's own lockscreen stays on until the last one has shown that Roost opens. */
@Stable
class SetupScreen(app: App) : Layer(app, "") {
    enum class Step(val word: String) { WELCOME("Welcome"), ACCESS("Access"), LOCK("Lockscreen"), READY("Ready") }
    private val again = app.s.setupDone
    var step by mutableStateOf(if (again) Step.WELCOME else Step.entries[app.s.setupStep.coerceIn(0, 3)]); private set
    private val scroll = ScrollState(0)
    /** "Try it now" was unlocked, and Roost is on since. */
    var worked by mutableStateOf(false); private set
    private var waits by mutableStateOf(false)

    init { focus.at = home() }
    /** After coming back from Android's pages: what comes next? */
    fun look() { if (done(focus.at) || !exists(focus.at) || step == Step.READY && focus.at == "back" && app.grants.ready) focus.at = home() }
    private fun done(id: String) = when (id) { "root" -> app.grants.root == true; "over" -> app.grants.overlay; "note" -> app.grants.notes; "try" -> worked; else -> false }
    private val asksButton get() = app.controller && !app.hearthSetsButtons
    override fun exists(id: String) = when (step) {
        Step.WELCOME -> id == "next" || id == "confirm" && asksButton || (id == "match" || id == "layout") && app.link.there
        Step.ACCESS -> id == "next" || id == "back" || id == "root" || id == "over" || id == "note" || id == "pin" && app.grants.pin
        Step.LOCK -> id == "next" || id == "back" || id == "words" || id == "numbers" || id == "game" || id == "combination"
        Step.READY -> id == "back" || id == "done" && worked || id == "skip" && !worked || id == "try" && app.grants.ready
    }
    /** What comes next on this step: the first thing still to do, else the way on. */
    override fun home(): String = when (step) {
        Step.WELCOME -> if (app.link.there) (if (app.s.matchHearth) "next" else "match") else if (asksButton && app.s.confirmLetter.isEmpty()) "confirm" else "next"
        Step.ACCESS -> if (app.grants.root != true) "root" else if (!app.grants.overlay) "over" else if (app.grants.pin) "pin" else if (!app.grants.notes) "note" else "next"
        Step.LOCK -> if (app.s.words) "words" else "numbers"
        Step.READY -> if (worked) "done" else if (app.grants.ready) "try" else "back"
    }
    private fun go(d: Int) { step = Step.entries[(step.ordinal + d).coerceIn(0, 3)]; if (!again) app.change { it.copy(setupStep = step.ordinal) }; scroll.dispatchRawDelta(-100_000f); focus.at = home() }
    override fun back(): Boolean { if (step != Step.WELCOME) { go(-1); return true }; if (again) { app.close(this); return true }; app.device.leave(); return true }

    override fun press(id: String) { when (id) {
        "next" -> go(1); "back" -> { app.sounds.back(); go(-1) }
        "match" -> { app.change { it.copy(matchHearth = !it.matchHearth) }; app.link.applySound() }
        "layout" -> app.change { it.copy(hearthButtons = !it.hearthButtons) }
        "confirm" -> app.show(LearnWindow(app) { focus.at = "next" })
        "root" -> if (app.grants.root == true) focus.at = home() else if (!waits) { waits = true; app.askRoot(true) { r -> waits = false; if (r) focus.at = home() else app.say("No root access. Allow Roost in Magisk", false) } }
        "over" -> if (app.grants.overlay) focus.at = home() else app.device.askOverlay()
        "note" -> if (app.grants.notes) focus.at = home() else app.device.askNotifications()
        "pin" -> app.show(app.pinQuestion())
        "words" -> app.change { it.copy(words = true) }; "numbers" -> app.change { it.copy(words = false) }
        "game" -> app.change { it.copy(lastGame = !it.lastGame) }
        "combination" -> app.show(CombinationWindow(app, if (app.hasCombination) CombinationWindow.Job.REMOVE else CombinationWindow.Job.SET))
        // only now, when it was seen that Roost opens, does Android's own lockscreen go
        "try" -> app.tryIt { app.turn(true) { ok -> worked = ok; focus.at = home() } }
        "done" -> finish()
        "skip" -> if (app.guard.on) app.turn(false) { finish() } else finish()
    } }
    /** The splash each time the setup is finished and "Try it now" has worked, and after the first time the tour by itself, as in the other apps. */
    private fun finish() {
        val splash = worked && app.animate
        app.change { it.copy(setupDone = true, setupStep = 0) }; app.goHome(); app.stack.removeAll { it is SetupScreen }
        val after = { app.tourWhenNew(); app.updates.automatic() }
        if (splash) { app.afterSplash = after; app.splash = true; app.sounds.splash() } else after()
    }

    private val missing: String get() { val g = app.grants; val l = listOfNotNull(if (g.root != true) "root access" else null, if (!g.overlay) "“Display over other apps”" else null); return if (l.isEmpty()) "" else l.joinToString(" and ") }
    private fun title() = when (step) { Step.WELCOME -> "Welcome to Roost"; Step.ACCESS -> "Let Roost do its work"; Step.LOCK -> "Your lockscreen"; Step.READY -> if (worked) "Roost is awake" else if (app.grants.ready) "See if it opens" else "Almost ready" }
    private fun text(): String = when (step) {
        Step.WELCOME -> "A calm lockscreen for your handheld." + if (app.link.there) " Hearth is here too, so Roost can follow it." else ""
        Step.ACCESS -> "Roost needs root and has to show over other apps, so it is there each time your device wakes."
        Step.LOCK -> "Choose how the time looks and what else is there. All of it can be changed later."
        Step.READY -> { val a = app.letter(Btn.A); val x = app.letter(Btn.X); when {
            worked -> "Next time your device wakes, the rooster is there. Hold $a to unlock, or $x to play your last game."
            app.grants.pin -> "Android has a PIN, pattern or password. Roost leaves it alone and stays off. See the step Access."
            !app.grants.ready -> "Roost still needs $missing. Allow it in the step Access, or skip this and do it later in Settings."
            else -> "Try your lockscreen once. When you have unlocked it, Roost turns off Android’s own. Skip leaves Roost off." } }
    }

    @Composable override fun Draw() { val pal = app.pal; val l = Step.entries; val i = step.ordinal
        LaunchedEffect(app.grants) { look() }
        // the buttons stand clear of Android's own bar and above an open keyboard, wherever they show
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime).only(WindowInsetsSides.Bottom)).then(if (app.upright) Modifier else Modifier.fireClearOfCamera())) {
            Strip()
            FireSetupFrame(FireApp.Roost, pal, l.map { it.word }, i, title(), compact = app.narrow, upright = app.upright, modifier = Modifier.weight(1f), text = text(), animate = app.animate, content = {
                if (step != Step.READY || app.grants.ready) Column(Modifier.weight(1f, false).wider().fireListFade(scroll).verticalScroll(scroll).padding(vertical = 8.dp, horizontal = FireSpec.EDGE), Arrangement.spacedBy(12.dp)) { when (step) {
                    Step.WELCOME -> { if (app.link.there) { Row("match", "Match Hearth", "Theme, accent and sound volume come from Hearth", app.s.matchHearth); Row("layout", "Use Hearth’s button layout", "The same button confirms in both", app.s.hearthButtons) }
                        if (asksButton) { val sub = if (app.s.confirmLetter.isNotEmpty()) "${app.letters.value}. Press to change" else "Press here, then press the button you use to confirm"
                            // below Hearth's two rows it is a row like them, else a card as in the other steps
                            if (app.link.there) Row("confirm", "Confirm button", sub, null) else Cards { m -> Opt("confirm", "Confirm button", sub, m, null) } } }
                    Step.ACCESS -> { val g = app.grants; val next = home(); Cards { m ->
                        Opt("root", "Root access", if (g.root == true) "Allowed in Magisk" else if (waits) "Magisk is asking you" else "Magisk asks you once", m, FireSetupTask(g.root == true, next == "root"))
                        Opt("over", "Display over other apps", if (g.overlay) "Allowed" else "Android asks on its own page", m, FireSetupTask(g.overlay, next == "over"))
                        if (g.pin) Opt("pin", "Android has a PIN", "Roost stays off while there is one. Press to open Android’s settings", m, FireSetupTask(false, next == "pin"))
                        else Opt("own", "Android’s lockscreen", if (app.guard.on) "Off, because Roost is on" else "Still on. It goes when you have tried Roost in the last step", m, null, quiet = true)
                        Opt("note", "Notifications", if (g.notes) "Allowed" else "Roost tells you if it ever turns itself off", m, FireSetupTask(g.notes, next == "note")) } }
                    Step.LOCK -> Cards { m ->
                        Opt("words", "Time in words", "“Just past quarter to ten”", m, FireSetupTask(app.s.words, true)); Opt("numbers", "Time in numbers", if (app.device.h24()) "“21:47”" else "“9:47”", m, FireSetupTask(!app.s.words, true))
                        Opt("game", "Last played game", if (app.link.there) "Hold ${app.letter(Btn.X)} to go straight back to it" else "Needs Hearth", m, FireSetupTask(app.s.lastGame, true)); Opt("combination", "Button combination", if (app.hasCombination) "Set. Press to remove it" else "Asks for your buttons before it unlocks", m, FireSetupTask(app.hasCombination, true)) }
                    Step.READY -> Cards { m -> Opt("try", "Try it now", if (worked) "It opened. Press to see it again" else "Shows your lockscreen, as it will be", m, FireSetupTask(worked, true)) }
                } }
            }) {
                // the setup has no hints: the key that goes back stands in its button
                if (step != Step.WELCOME) Wide("back", "Back", key = if (app.controller) app.letter(Btn.B) else null)
                when (step) { Step.READY -> if (worked) Wide("done", "Done", main = true) else Wide("skip", "Skip")
                    // "Skip" is never in the accent colour
                    Step.ACCESS -> { val word = fireSetupNext(true, app.grants.ready && app.grants.notes); Wide("next", word, main = word == "Next") }
                    else -> Wide("next", "Next", main = true) }
            }
        }
    }
    @Composable private fun Wide(id: String, label: String, main: Boolean = false, key: String? = null) = FireWideButton(label, app.pal, lit(id), Modifier.alpha(if (app.setupRow) 1f else 0f).item(this, id, label), main, key = key, animate = app.animate)
    @Composable private fun Row(id: String, title: String, sub: String, on: Boolean?) { val pal = app.pal; val lit = lit(id); val shape = RoundedCornerShape(FireSpec.CARD_RADIUS)
        androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().follow(this, id).fireFocus(lit, FireFocusKind.Grow, FireSpec.CARD_RADIUS, pal, app.animate).clip(shape).fireFocusFill(lit, pal, shape, app.animate, Modifier.fireGlass(pal, shape)).item(this, id, title).padding(horizontal = 20.dp, vertical = 16.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) { Txt(title, FireType.SETUP_CHOICE, fireInk(lit, pal.onFocus, pal.text, app.animate), weight = FontWeight.SemiBold); Txt(sub, FireType.SMALL, fireInk(lit, pal.onFocusSub, pal.sub, app.animate), lines = 2) }
            if (on != null) FireSwitch(on, pal, onFocusFill = lit) } }
    /** Two cards beside each other and equally high, on 4:3 too; under each other held upright. */
    @Composable private fun Cards(content: @Composable (Modifier) -> Unit) {
        if (app.narrow && app.upright) Column(verticalArrangement = Arrangement.spacedBy(FireSpec.EDGE)) { content(Modifier.fillMaxWidth()) }
        else androidx.compose.ui.layout.Layout({ content(Modifier) }) { m, c -> val gap = FireSpec.GAP.roundToPx(); val under = 16.dp.roundToPx(); val w = (c.maxWidth - gap) / 2
            val rows = m.chunked(2).map { r -> val h = r.maxOf { it.minIntrinsicHeight(w) }; r.map { it.measure(androidx.compose.ui.unit.Constraints.fixed(w, h)) } }
            layout(c.maxWidth, rows.sumOf { it[0].height } + under * (rows.size - 1).coerceAtLeast(0)) { var y = 0; rows.forEach { r -> r.forEachIndexed { i, x -> x.place(i * (w + gap), y) }; y += r[0].height + under } } } }
    @Composable private fun Opt(id: String, title: String, sub: String, m: Modifier, task: FireSetupTask?, quiet: Boolean = false) = FireOptionCard(title, sub, app.pal, lit(id), m.follow(this, id).then(if (exists(id)) Modifier.item(this, id, title) else Modifier), app.animate, task, quiet)
}
