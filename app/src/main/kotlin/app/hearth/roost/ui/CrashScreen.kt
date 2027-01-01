package app.hearth.roost.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import app.hearth.roost.firelight.*

/** After a crash, at the next start: what happened, in plain words, on a page of its own. The report goes nowhere by itself, and its raw text never shows. */
@Stable
class CrashScreen(app: App, private val report: String) : Layer(app, "go") {
    override val hints get() = listOf(Hint(Btn.A, "Select"), Hint(Btn.B, "Continue"))
    override fun exists(id: String) = id == "go" || id == "copy"; override fun home() = "go"
    override fun press(id: String) { if (id == "copy") { app.device.copyText("Roost", report); app.say("Copied") } else back() }
    /** The tour and a look for a new version waited for this page. */
    override fun back(): Boolean { app.close(this); app.tourWhenNew(); return true }
    @Composable override fun Draw() = Column(Modifier.fillMaxSize().then(if (app.upright) Modifier else Modifier.fireClearOfCamera())) { Strip()
        FireStateScreen("Roost stopped", "Something went wrong the last time, but nothing stays blocked when Roost stops.", app.pal, Modifier.weight(1f), mark = { FireDimMark(FireApp.Roost, app.pal) }) {
            Pill(this@CrashScreen, "go", "Continue", style = FireButtonStyle.Accent); Pill(this@CrashScreen, "copy", "Copy details", style = FireButtonStyle.Glass) }
        if (app.showsHints) HintBar(this@CrashScreen, hintsOf(this@CrashScreen)) }
}
