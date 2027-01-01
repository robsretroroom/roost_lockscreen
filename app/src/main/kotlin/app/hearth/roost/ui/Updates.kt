package app.hearth.roost.ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.hearth.roost.BuildConfig
import app.hearth.roost.firelight.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class Release(val version: String, val apk: String?, val sha: String?, val notes: String)

/** Looks for new versions on GitHub. A download is only offered to Android when its checksum is the published one. */
@Stable
class Updates(private val app: App, private val dir: File) {
    var state by mutableStateOf(FireUpdate("Roost", app.version, BuildConfig.UPDATE_NAME)); private set
    var release: Release? = null; private set
    /** The tests put GitHub's answer in here. */
    var fetch: (String) -> String = { u -> open(u).inputStream.use { it.readBytes().decodeToString() } }

    companion object {
        private fun nums(v: String) = v.trimStart('v', 'V').substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        fun newer(a: String, b: String): Boolean {
            val x = nums(a); val y = nums(b)
            for (i in 0 until maxOf(x.size, y.size)) { val p = x.getOrElse(i) { 0 }; val q = y.getOrElse(i) { 0 }; if (p != q) return p > q }
            fun test(v: String) = v.substringAfter('-', "").let { s -> if (s.isEmpty()) Int.MAX_VALUE else s.filter { it.isDigit() }.toIntOrNull() ?: 0 }
            return test(a) > test(b)
        }
        /** The highest version, whatever order GitHub lists them in. A release without an app is passed over. */
        fun pick(json: String, tests: Boolean): Release? {
            val l = Json.parseToJsonElement(json).jsonArray.map { it.jsonObject }
            fun url(r: JsonObject, end: String) = r["assets"]?.jsonArray.orEmpty().map { it.jsonObject }.firstOrNull { it["name"]?.jsonPrimitive?.contentOrNull?.endsWith(end) == true }?.get("browser_download_url")?.jsonPrimitive?.contentOrNull
            fun tag(r: JsonObject) = r["tag_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val r = l.filter { Regex("v?\\d.*").matches(tag(it)) && it["draft"]?.jsonPrimitive?.booleanOrNull != true && (tests || it["prerelease"]?.jsonPrimitive?.booleanOrNull != true) && url(it, ".apk") != null }.reduceOrNull { a, b -> if (newer(tag(b), tag(a))) b else a } ?: return null
            return Release(tag(r).trimStart('v', 'V'), url(r, ".apk"), url(r, ".apk.sha256"), r["body"]?.jsonPrimitive?.contentOrNull.orEmpty())
        }
        /** The part of CHANGELOG.md about [version]. */
        fun changes(log: String, version: String): String? = log.replace("\r", "").split(Regex("(?m)^## ")).drop(1).firstOrNull { it.lineSequence().first().trim() == version }?.substringAfter('\n', "")
        private fun open(u: String): HttpURLConnection {
            if (!u.startsWith("https://")) throw IOException("not https")
            val c = URL(u).openConnection() as HttpURLConnection; c.connectTimeout = 15000; c.readTimeout = 30000; c.setRequestProperty("User-Agent", "Roost/${BuildConfig.VERSION_NAME}")
            if (c.responseCode !in 200..299) throw IOException("answer ${c.responseCode}"); return c
        }
    }

    /** Opens what is downloaded, and says how long it is. The tests put their own in here. */
    var load: (String) -> Pair<java.io.InputStream, Long> = { u -> open(u).let { it.inputStream to it.contentLengthLong } }

    /** A version that was found by itself and not told yet: a window, the setup or the tour was open, or Roost wasn't on the screen. */
    var untold by mutableStateOf<String?>(null); private set
    /** Tells it once nothing is in the way. Only then does it count as told, and as looked for: when Roost ends before, the next start looks again. */
    fun tell() { val v = untold ?: return; if (!app.free || state.download != null) return; untold = null; app.change { it.copy(toldVersion = v, lastCheck = app.device.now()) }; app.say("Roost $v is available") }

    /** The row was pressed. While it loads it only says so: a second download would start into the same file. */
    fun pressed() { val d = state.download; if (d != null) app.say(fireStillDownloading(d.progress), null) else if (state.available != null) app.show(UpdateQuestion(app)) else check(true) }

    /** [then]: a newer version was found. */
    fun check(asked: Boolean, then: () -> Unit = {}) {
        if (state.download != null) return
        if (asked) state = state.copy(answer = FireUpdateAnswer.Looking)
        val tests = app.s.tests
        app.work({ runCatching { pick(fetch("https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/releases?per_page=30"), tests) } }) { r ->
            r.onSuccess { x ->
                val new = x != null && newer(x.version, app.version); release = if (new) x else null
                state = state.copy(answer = if (new) null else if (asked) FireUpdateAnswer.UpToDate else state.answer, available = if (new) x!!.version else null)
                if (asked) app.chime()
                if (new) then(); untold = if (new && !asked && state.download == null && app.s.toldVersion != x!!.version) x.version else null
                if (untold == null) app.change { it.copy(lastCheck = app.device.now()) } else tell()
            }.onFailure { app.keeper.note("No answer about updates: $it"); if (asked) { state = state.copy(answer = FireUpdateAnswer.Unreachable); app.chime() } }
        }
    }
    fun automatic() { val now = app.device.now(); if (untold == null && app.s.autoUpdate && app.s.setupDone && (now < app.s.lastCheck || now - app.s.lastCheck > 24 * 3600_000L)) check(false) }

    fun download() {
        val r = release ?: return; if (state.download != null) return
        if (!app.device.hasInstall()) { app.askInstall { app.change { it.copy(goesOn = app.device.now()) } }; return }
        if (r.apk == null || r.sha == null) { app.say("This release has no app yet. Try again later", false); return }
        state = state.copy(download = FireDownload(null))
        app.work({
            runCatching {
                val want = Regex("[0-9a-fA-F]{64}").find(load(r.sha).first.use { it.readBytes().decodeToString() })?.value?.lowercase() ?: throw IOException("no checksum")
                dir.mkdirs(); val f = File(dir, "Roost.apk"); val d = java.security.MessageDigest.getInstance("SHA-256"); val (from, all) = load(r.apk); var n = 0L
                from.use { i -> f.outputStream().use { o -> val b = ByteArray(1 shl 16); while (true) { val k = i.read(b); if (k < 0) break; d.update(b, 0, k); o.write(b, 0, k); n += k; if (all > 0) state = state.copy(download = FireDownload(n.toFloat() / all)) } } }
                if (d.digest().joinToString("") { "%02x".format(it) } != want) { f.delete(); throw IOException("checksum") }
                f
            }
        }) { x -> state = state.copy(download = null); x.onSuccess { if (app.device.install(it)) app.chime() else app.say("Android didn’t open the installer. Try again", false) }.onFailure { app.keeper.note("The update didn’t load: $it"); app.say(if (it.message == "checksum") "The download was damaged. Try again" else "The download didn’t work. Try again", false) } }
    }
    /** Back from Android's page for "Install apps", which was opened for an update: it goes on by itself, also when Roost was started anew meanwhile. */
    fun goOn() {
        val t = app.s.goesOn; if (t == 0L) return; app.change { it.copy(goesOn = 0) }
        if (app.device.now() - t !in 0..600_000L) return
        if (!app.device.hasInstall()) app.say("Allow Roost to install apps first", false) else if (release != null) download() else check(false) { download() }
    }
    /** The installer is done or was cancelled long ago: the file is of no use any more. */
    fun clear() { dir.listFiles()?.forEach { if (app.device.now() - it.lastModified() > 24 * 3600_000L || app.device.installed(it) == true) it.delete() } }
}

/** CHANGELOG.md, as it was when this version was built. */
fun App.changesText(): String? = device.asset("licences/CHANGELOG.md")
/** NOTICE.md in parts: "## name", then "Licence:", "By:" and "Text:" (a file beside it), then what else there is to say. */
fun App.licences(): List<FireLicence> = device.asset("licences/NOTICE.md")?.let { parseLicences(it) { n -> device.asset("licences/$n") } }.orEmpty()
fun parseLicences(notice: String, text: (String) -> String?): List<FireLicence> = notice.replace("\r", "").split(Regex("(?m)^## ")).drop(1).map { p ->
    val l = p.lines(); fun of(k: String) = l.firstOrNull { it.startsWith("$k: ") }?.removePrefix("$k: ")?.trim().orEmpty()
    val more = l.drop(1).filter { s -> listOf("Licence: ", "By: ", "Text: ").none { s.startsWith(it) } }.joinToString("\n").trim()
    FireLicence(l[0].trim(), of("Licence"), of("By"), listOfNotNull(more.ifEmpty { null }, of("Text").ifEmpty { null }?.let(text)?.trim()).joinToString("\n\n"))
}
