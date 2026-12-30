package app.hearth.roost

import app.hearth.roost.guard.Out
import app.hearth.roost.guard.Root
import app.hearth.roost.guard.Shell
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** The sound when the power button turns the screen off, and every reason to stay silent. */
class OffSoundTest {
    private var on = true; private var sounds = true; private var time = 0L; private var asked = 0; private var played = 0; private val notes = ArrayList<String>()
    private var shell: (String) -> Out? = { say("power_button") }
    private fun say(why: String) = Out(0, "  mLastGlobalSleepReason=$why")
    private val root = Root(Shell { c, _ -> asked++; assertEquals("only the fixed question", Root.SLEEP_REASON, c); shell(c) })
    private val sound = OffSound(root, { it.run() }, { on && sounds }, { time }, { notes += it }, { played++ })
    private val own = Executors.newSingleThreadExecutor()
    @After fun away() { own.shutdownNow() }

    @Test fun thePowerButton() { sound.went(); assertEquals("once", 1, played); sound.went(); assertEquals("and once for the next press", 2, played) }
    @Test fun byItself() { for (why in listOf("timeout", "application", "device_admin", "lid_switch", "sleep_button", "accessibility", "force_suspend")) { shell = { say(why) }; sound.went(); assertEquals(why, 0, played); assertTrue(notes.last(), why in notes.last()) } }
    @Test fun theReasonIsNotKnown() { for (o in listOf(null, Out(1, ""), Out(0, ""), Out(0, "  mLastGlobalSleepReason="), Out(0, "  mLastGlobalSleepReason=4"), Out(1, "  mLastGlobalSleepReason=power_button"), Out(0, "  mLastSleepReason=power_button\n  mLastGlobalSleepReason=timeout"))) { shell = { o }; sound.went(); assertEquals("${o?.text}", 0, played); assertTrue("doesn’t say" in notes.last()) } }
    @Test fun androidTwelvesWord() { shell = { Out(0, "  mLastSleepReason=power_button") }; sound.went(); assertEquals(1, played) }
    @Test fun interfaceSoundsOff() { sounds = false; sound.went(); assertEquals(0, played); assertEquals("nobody is even asked", 0, asked) }
    @Test fun roostIsOff() { on = false; sound.went(); assertEquals(0, played); assertEquals(0, asked) }
    @Test fun anAnswerThatComesTooLate() { shell = { time += OffSound.LATE_MS + 1; say("power_button") }; sound.went(); assertEquals(0, played) }
    /** Whatever goes wrong, it ends here. */
    @Test fun nothingComesOut() { shell = { throw IllegalStateException() }; sound.went(); assertEquals(0, played); shell = { say("power_button") }
        OffSound(root, { it.run() }, { true }, { 0 }, {}, { throw IllegalStateException() }).went(); OffSound(root, { it.run() }, { throw IllegalStateException() }, { 0 }, {}, {}).went(); OffSound(root, { throw java.util.concurrent.RejectedExecutionException() }, { true }, { 0 }, {}, {}).apply { went(); warm() } }
    /** The question hangs: who called goes on at once. */
    @Test fun nobodyWaitsForTheQuestion() { val gate = CountDownLatch(1); shell = { gate.await(10, TimeUnit.SECONDS); say("power_button") }; val s = OffSound(root, own, { true }, { 0 }, {}, { played++ }); val t = System.nanoTime(); repeat(3) { s.went() }; assertTrue((System.nanoTime() - t) / 1_000_000 < 1000); assertEquals(0, played); gate.countDown() }
}
