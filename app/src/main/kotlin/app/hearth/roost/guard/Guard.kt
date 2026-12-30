package app.hearth.roost.guard

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/** Why Roost turned itself off. [words] is what the notification and the settings say. */
enum class Off(val title: String, val words: String) {
    USER("Roost is off", ""),
    CRASHED("Roost turned itself off", "It stopped twice within five minutes."),
    NOT_DRAWN("Roost turned itself off", "Its lockscreen didn’t show within five seconds."),
    ROOT("Roost turned itself off", "It has no root access any more. Allow it in Magisk."),
    OVERLAY("Roost turned itself off", "“Display over other apps” is not allowed any more."),
    STOPPED("Roost turned itself off", "It was stopped twice within five minutes."),
    PIN("Roost is off", "Android has a PIN, pattern or password. Roost leaves that alone."),
}
/** Why Roost can't be turned on. */
enum class Refusal { PIN, ROOT, OVERLAY, LOCK }

/** What the guard keeps on the disk. It is no setting and never leaves the device. */
@Serializable
data class GuardState(
    val on: Boolean = false,
    /** How Android's lockscreen was before Roost turned it off: "on" or "off". Empty: Roost hasn't touched it. */
    val before: String = "",
    val crashes: List<Long> = emptyList(),
    /** When it was last turned on: what crashed before that doesn't count. */
    val since: Long = 0,
    /** Why it is off, the name of an [Off]. */
    val why: String = "",
    /** Android's lockscreen should be back and isn't: there was no root for it. */
    val owed: Boolean = false,
)

/** Android, as the guard sees it. */
interface World {
    fun now(): Long
    /** A PIN, a pattern or a password is set. */
    fun secure(): Boolean
    fun overlay(): Boolean
    fun tell(title: String, text: String)
    /** Starts or stops the service that listens for the screen. */
    fun listen(on: Boolean)
    /** Turns the part that keeps the Home button still on or off, beside whatever else is on. False: it couldn't. */
    fun homeKey(on: Boolean): Boolean
    /** When Roost crashed or stopped answering, as Android remembers it. */
    fun exits(): List<Long>
    /** How long the device has been running, sleep included. */
    fun running(): Long
}

/**
 * Nobody gets locked out: this alone turns Roost on and off, notes how Android's lockscreen was and puts it back, and counts crashes. Every
 * function may ask for root and take a moment, so none of them runs on the main thread, except [crashed].
 */
class Guard(private val file: File, val root: Root, val blocker: Blocker, private val world: World, private val log: Log, private val stay: Stay? = null, private val app: String = "app.hearth.roost") {
    @Volatile var state: GuardState = read(); private set
    /** Told after every change. */
    @Volatile var changed: () -> Unit = {}

    private fun read(): GuardState = runCatching { json.decodeFromString(GuardState.serializer(), file.readText()) }.getOrDefault(GuardState())
    private fun keep(s: GuardState) { if (s != state) { state = s; writeSafely(file, json.encodeToString(GuardState.serializer(), s)); changed() } }

    /** Turns Roost on, or says what is in the way. Android's lockscreen is noted on the disk before it is touched. */
    @Synchronized fun turnOn(): Refusal? {
        if (world.secure()) return Refusal.PIN
        if (!world.overlay()) return Refusal.OVERLAY
        if (!root.check()) return Refusal.ROOT
        val was = root.lockDisabled() ?: return Refusal.LOCK
        // a note that is there already is the true one: what Android says now may be Roost's own doing
        keep(state.copy(before = state.before.ifEmpty { if (was) "off" else "on" }))
        if (!was && !root.setLockDisabled(true)) { restore(); return Refusal.LOCK }
        keep(state.copy(on = true, crashes = emptyList(), since = world.now(), why = "", owed = false)); world.listen(true); settle(); log.add("Turned on. Android’s lockscreen was ${state.before}"); return null
    }

    /** What is needed beside the service while Roost is on, once root answers: the helper, and the part that keeps Home still. */
    @Synchronized fun settle() {
        if (!state.on) return
        stay?.start(state.before)
        if (!world.homeKey(true) && !(root.mayTurnService(app) && world.homeKey(true))) log.add("The Home button can’t be kept still")
    }

    /** Puts Android's lockscreen back as it was. False when there is no root for it: then the note stays for the next time. */
    private fun restore(): Boolean = when (state.before) {
        "" -> true
        "off" -> { keep(state.copy(before = "", owed = false)); true }
        else -> { var ok = false; for (i in 1..3) { ok = root.setLockDisabled(false); if (ok) break }
            keep(if (ok) state.copy(before = "", owed = false) else state.copy(owed = true)); log.add(if (ok) "Android’s lockscreen is back" else "Android’s lockscreen could not be brought back"); ok }
    }

    /** Frees everything, puts Android's lockscreen back, and says so unless the player did it himself. */
    @Synchronized fun turnOff(why: Off): Boolean {
        stay?.stop(); world.homeKey(false)
        val was = state.on; keep(state.copy(on = false, why = if (why == Off.USER) "" else why.name))
        val free = blocker.free(); val back = restore(); world.listen(false); log.add("Turned off: ${why.name.lowercase()}")
        if (was && why != Off.USER || !free || !back) world.tell(why.title, listOf(why.words, when { !back -> "Android’s lockscreen could not be brought back, because root is gone. Allow Roost in Magisk, then open Roost."; why != Off.USER -> "Android’s lockscreen is back as it was."; else -> "" }, if (free) "" else "If Home doesn’t work, restart the device.").filter { it.isNotEmpty() }.joinToString(" "))
        return free && back
    }

    /** A crash, noted while Roost goes down. */
    fun crashed() = keep(state.copy(crashes = near(state.crashes + world.now())))
    private fun near(l: List<Long>): List<Long> { val now = world.now(); val out = ArrayList<Long>(); for (t in l.filter { it >= state.since && it in now - SPAN..now + 1000 }.sorted()) if (out.isEmpty() || t - out.last() > SAME) out += t; return out }

    /** Whenever Roost's process begins: after two crashes within five minutes it turns itself off. What was owed is made good. */
    @Synchronized fun atStart() {
        if (blocker.wasEnded()) { log.add("Roost hung and was ended by the watcher"); crashed() }
        if (stay?.gaveUp() == true && state.on) { log.add("Stopped twice within five minutes"); turnOff(Off.STOPPED); return }
        if (state.on) { val all = near(state.crashes + world.exits()); keep(state.copy(crashes = all)); if (all.size >= 2) { turnOff(Off.CRASHED); return }; if (world.secure()) { turnOff(Off.PIN); return } }
        else if (state.owed && !world.secure()) { if (restore()) world.tell("Android’s lockscreen is back", "Roost has root access again and put it back as it was.") }
    }

    /** Before the lockscreen shows: may it? Whatever is missing turns Roost off. */
    @Synchronized fun beforeLock(): Boolean {
        if (!state.on) return false
        if (world.secure()) { turnOff(Off.PIN); return false }
        if (!world.overlay()) { turnOff(Off.OVERLAY); return false }
        // once more after a miss: right after the device wakes Magisk can be slow
        if (!root.check() && !root.check()) {
            // Magisk itself may still be starting: this once there is no lockscreen, and Roost stays on
            if (world.running() < STARTING) { log.add("No root yet, the device has only just started: no lockscreen this time"); return false }
            turnOff(Off.ROOT); return false
        }
        return true
    }

    companion object {
        const val SPAN = 5 * 60_000L
        /** After a restart root can take a while. Only when this has gone by is it gone. */
        const val STARTING = 3 * 60_000L
        /** Android and Roost both note a crash: closer together than this it is the same one. */
        const val SAME = 4000L
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    }
}
