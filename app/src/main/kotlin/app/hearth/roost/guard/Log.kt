package app.hearth.roost.guard

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * What Roost did, for the log that can be copied in Settings. It stays on the device. No press of the button combination, nothing about it
 * and no name of a game ever goes in here.
 */
class Log(private val file: File, private val now: () -> Long = System::currentTimeMillis) {
    private val lines = ArrayDeque<String>()
    init { runCatching { if (file.isFile) lines.addAll(file.readLines().takeLast(MOST)) } }
    @Synchronized fun add(what: String) {
        lines += SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(now())) + "  " + what
        while (lines.size > MOST) lines.removeFirst()
        runCatching { file.parentFile?.mkdirs(); file.writeText(lines.joinToString("\n")) }
    }
    @Synchronized fun text(): String = lines.joinToString("\n")
    companion object { const val MOST = 300 }
}
