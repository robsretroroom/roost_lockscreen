package app.hearth.roost

import app.hearth.roost.guard.Combination
import app.hearth.roost.guard.GuardState
import app.hearth.roost.guard.Refusal
import java.io.File

/** What Roost asks Android for. The tests put a device of their own in here. */
interface Device {
    fun now(): Long = System.currentTimeMillis()
    fun h24(): Boolean = true
    fun battery(): Int? = null

    /** A PIN, a pattern or a password is set. */
    fun hasPin(): Boolean
    /** Android's page where it can be removed. */
    fun openSecurity()
    fun hasOverlay(): Boolean
    fun askOverlay()
    fun hasNotifications(): Boolean
    fun askNotifications()
    fun hasInstall(): Boolean
    fun askInstall()

    fun install(f: File): Boolean
    /** True: this app is installed in this version or a newer one. Null: it can't be read. */
    fun installed(apk: File): Boolean?
    fun openPage(url: String) {}
    fun copyText(label: String, text: String) {}
    fun vibrate() {}
    fun leave() {}
    /** Lets the person choose a picture. [then] gets it opened, or null when it can't be read; it isn't called when nothing was chosen. */
    fun pickImage(then: (java.io.InputStream?) -> Unit) {}
    fun hearthInstalled(): Boolean = false
    /** The background of the game played last, as Hearth has it, and that picture, opened. Takes a moment. */
    fun lastArt(): Art = Art.None
    fun openArt(address: String): java.io.InputStream? = null
    /** A controller is built in, connected or was used. */
    fun pad(): Boolean = app.hearth.roost.firelight.FireController.device != null
    /** The texts that lie in the app itself: licences and what changed. */
    fun asset(name: String): String? = null
}

/** The part that turns the lockscreen on and off, as the settings see it. Every answer comes later, on the main thread. */
interface Keeper {
    val combination: Combination
    val state: GuardState
    /** Told on the main thread whenever [state] changed. */
    var changed: () -> Unit
    fun on(then: (Refusal?) -> Unit)
    fun off(then: () -> Unit = {})
    fun root(ask: Boolean, then: (Boolean) -> Unit)
    /** Shows the real lockscreen once; [unlocked] is called when it was unlocked, and not when it was left in another way. */
    fun tryNow(unlocked: () -> Unit)
    fun log(): String
    /** Writes a line into the log: what exactly failed, where a message only says what to do. */
    fun note(text: String) {}
}
