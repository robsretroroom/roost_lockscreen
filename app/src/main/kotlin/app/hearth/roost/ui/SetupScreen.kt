package app.hearth.roost.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
        Step.READY -> id == "back" || id == "done" && worked || id == "skip" && !worked || id == "try" && app.grants.ready || id in tasks
    }
    /** Without Hearth there is no last game, and without a controller nobody could enter a combination. One that is on can always go. */
    override fun dead(id: String) = id == "game" && !app.link.there || id == "combination" && !app.canEnter && !app.hasCombination
    /** What the last step still waits for. */
    private val todo: List<String> get() { val g = app.grants; return listOfNotNull(if (g.root != true) "root" else null, if (!g.overlay) "over" else null, if (g.pin) "pin" else null) }
    /** What stands on the last step: a single open task alone, several with the ones that are done below them. */
    private val tasks: List<String> get() { val o = todo; return if (step != Step.READY || o.size < 2) o else o + listOf("root", "over").filter { it !in o } }
    /** What comes next on this step: the first thing still to do, else the way on. */
    override fun home(): String = when (step) {
        Step.WELCOME -> if (app.link.there) (if (app.s.matchHearth) "next" else "match") else if (asksButton && app.s.confirmLetter.isEmpty()) "confirm" else "next"
        Step.ACCESS -> if (app.grants.root != true) "root" else if (!app.grants.overlay) "over" else if (app.grants.pin) "pin" else if (!app.grants.notes) "note" else "next"
        Step.LOCK -> if (app.s.words) "words" else "numbers"
        Step.READY -> if (worked) "done" else todo.firstOrNull() ?: "try"
    }
    private fun go(d: Int) { step = Step.entries[(step.ordinal + d).coerceIn(0, 3)]; if (!again) app.change { it.copy(setupStep = step.ordinal) }; scroll.dispatchRawDelta(-100_000f); focus.at = home() }
    override val leaves get() = step == Step.WELCOME && !again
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
        "combination" -> if (app.hasCombination) app.dropCombination() else app.show(CombinationWindow(app, CombinationWindow.Job.SET))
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
    private fun title() = when (step) { Step.WELCOME -> "Welcome to Roost"; Step.ACCESS -> "Access for Roost"; Step.LOCK -> "Your lockscreen"; Step.READY -> if (worked) "Roost is awake" else if (app.grants.ready) "See if it opens" else "Almost ready" }
    private fun text(): String = when (step) {
        Step.WELCOME -> "A calm lockscreen for your handheld."
        Step.ACCESS -> "Roost needs root and has to show over other apps, so it is there each time your device wakes. " + if (app.guard.on) "Android’s lockscreen is off, because Roost is on." else "Android’s lockscreen stays on until you have tried Roost in the last step."
        Step.LOCK -> "Choose how the time looks and what else is there. All of it can be changed later."
        Step.READY -> { val a = app.letter(Btn.A); val x = app.letter(Btn.X); when {
            worked -> "Next time your device wakes, the rooster is there. " + if (app.controller) (if (app.plays) "Hold $a to unlock, or $x to play your last game." else "Hold $a to unlock.") else if (app.plays) "With a finger, hold “Hold to unlock”, or “Hold to play” for your last game." else "Hold the hint at the bottom right with a finger to unlock."
            app.grants.pin -> "Android has a PIN, pattern or password. Roost leaves it alone and stays off while there is one."
            !app.grants.ready -> "Roost still needs $missing. Allow it here, or skip this and do it later in Settings."
            else -> "Try your lockscreen once. When you have unlocked it, Roost turns off Android’s own. Skip leaves Roost off." } }
    }

    @Composable override fun Draw() { val pal = app.pal; val l = Step.entries; val i = step.ordinal
        LaunchedEffect(app.grants) { look() }
        // the buttons stand clear of Android's own bar and above an open keyboard, wherever they show
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime).only(WindowInsetsSides.Bottom)).then(if (app.upright) Modifier else Modifier.fireClearOfCamera())) {
            Strip()
            FireSetupFrame(FireApp.Roost, pal, l.map { it.word }, i, title(), compact = app.narrow, upright = app.upright, modifier = Modifier.weight(1f), text = text(), animate = app.animate, content = {
                if (step == Step.WELCOME && app.link.there) FireSetupRows(pal, Modifier.weight(1f, false), scroll) { HearthRows() }
                else if (step == Step.READY && tasks.size > 1) FireSetupRows(pal, Modifier.weight(1f, false), scroll) { tasks.forEach { Task(it) } }
                else Column(Modifier.weight(1f, false).wider().fireListFade(scroll).verticalScroll(scroll).padding(vertical = 8.dp, horizontal = FireSpec.EDGE), Arrangement.spacedBy(12.dp)) { when (step) {
                    // below Hearth's two rows the confirm button is a row like them, else a card as in the other steps
                    Step.WELCOME -> if (asksButton) Cards { m -> Opt("confirm", FireHearthWords.CONFIRM, confirmSub(), m, null) }
                    Step.ACCESS -> { val g = app.grants; val next = home(); Cards { m ->
                        Opt("root", "Root access", if (g.root == true) "Allowed in Magisk" else if (waits) "Magisk is asking you" else "Magisk asks you once", m, FireSetupTask(g.root == true, next == "root"))
                        Opt("over", "Display over other apps", if (g.overlay) "Allowed" else "Android asks on its own page", m, FireSetupTask(g.overlay, next == "over"))
                        if (g.pin) Opt("pin", "Android has a PIN", "Roost stays off while there is one. Press to open Android’s settings", m, FireSetupTask(false, next == "pin"))
                        Opt("note", "Notifications", if (g.notes) "Allowed" else "Roost tells you if it ever turns itself off", m, FireSetupTask(g.notes, next == "note")) } }
                    Step.LOCK -> Cards { m ->
                        Opt("words", "Time in words", "“Just past quarter to ten”", m, FireSetupTask(app.s.words, true)); Opt("numbers", "Time in numbers", if (app.device.h24()) "“21:47”" else "“9:47”", m, FireSetupTask(!app.s.words, true))
                        Opt("game", "Last played game", if (!app.link.there) "Needs Hearth" else if (app.controller) "Hold ${app.letter(Btn.X)} to go straight back to it" else "One hold goes straight back to it", m, FireSetupTask(app.plays, app.link.there)); Opt("combination", "Button combination", if (app.hasCombination) "Set. Press to remove it" else if (app.canEnter) "Asks for your buttons before it unlocks" else "Needs a controller", m, FireSetupTask(app.hasCombination, app.canEnter || app.hasCombination)) }
                    Step.READY -> Cards { m -> val o = todo.singleOrNull(); if (o != null) words(o).let { (t, s) -> Opt(o, t, s, m, FireSetupTask(false, true)) } else Opt("try", "Try it now", if (worked) "It opened. Press to see it again" else "Shows your lockscreen, as it will be", m, FireSetupTask(worked, true)) }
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
    private fun confirmSub() = if (app.s.confirmLetter.isEmpty()) FireHearthWords.CONFIRM_SUB else FireHearthWords.confirmSet(app.letters.confirm)
    /** What can come from Hearth, and below it the confirm button, unless that comes from there too: rows in one box, with the words of every app. */
    @Composable private fun HearthRows() {
        Row("match", FireHearthWords.MATCH, FireHearthWords.matchSub(), app.s.matchHearth); Row("layout", FireHearthWords.LAYOUT, FireHearthWords.LAYOUT_SUB, app.s.hearthButtons)
        if (asksButton) Row("confirm", FireHearthWords.CONFIRM, confirmSub(), null) }
    @Composable private fun Row(id: String, title: String, sub: String, on: Boolean?) { val lit = lit(id); FireSettingRow(title, app.pal, lit, Modifier.follow(this, id).item(this, id), sub = sub, animate = app.animate) { if (on != null) FireSwitch(on, app.pal, onFocusFill = lit) } }
    /** A task of the last step, and how to get it done. */
    private fun words(id: String): Pair<String, String> = when (id) { "root" -> "Root access" to if (app.grants.root == true) "Allowed in Magisk" else if (waits) "Magisk is asking you" else "Press here, then allow Roost in Magisk"
        "over" -> "Display over other apps" to if (app.grants.overlay) "Allowed" else "Press here, then allow it on Android’s page"; else -> "Android has a PIN" to "Press here, then remove it in Android’s settings" }
    @Composable private fun Task(id: String) { val (t, s) = words(id); FireSettingRow(t, app.pal, lit(id), Modifier.follow(this, id).item(this, id), sub = s, ember = id !in todo, animate = app.animate) }
    /** Two cards beside each other and equally high, on 4:3 too; under each other held upright. */
    @Composable private fun Cards(content: @Composable (Modifier) -> Unit) {
        if (app.narrow && app.upright) Column(verticalArrangement = Arrangement.spacedBy(FireSpec.EDGE)) { content(Modifier.fillMaxWidth()) }
        else androidx.compose.ui.layout.Layout({ content(Modifier) }) { m, c -> val gap = FireSpec.GAP.roundToPx(); val under = FireSpec.EDGE.roundToPx(); val w = (c.maxWidth - gap) / 2
            val rows = m.chunked(2).map { r -> val h = r.maxOf { it.minIntrinsicHeight(w) }; r.map { it.measure(androidx.compose.ui.unit.Constraints.fixed(w, h)) } }
            layout(c.maxWidth, rows.sumOf { it[0].height } + under * (rows.size - 1).coerceAtLeast(0)) { var y = 0; rows.forEach { r -> r.forEachIndexed { i, x -> x.place(i * (w + gap), y) }; y += r[0].height + under } } } }
    @Composable private fun Opt(id: String, title: String, sub: String, m: Modifier, task: FireSetupTask?) = FireOptionCard(title, sub, app.pal, lit(id), m.follow(this, id).then(if (exists(id)) Modifier.item(this, id, title) else Modifier), app.animate, task)
}
