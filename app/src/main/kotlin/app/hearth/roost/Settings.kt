package app.hearth.roost

import app.hearth.roost.guard.writeSafely
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/** Everything the player can choose, and what Roost remembers of it. The button combination is not in here, see [app.hearth.roost.guard.Combination]. */
@Serializable
data class Settings(
    val theme: String = "Dark", val accent: Int = 0,
    val matchHearth: Boolean = false, val hearthButtons: Boolean = false,
    /** The button Android calls B confirms. */
    val confirmIsB: Boolean = false,
    /** The letter printed on the button that confirms, "" while nobody said. */
    val confirmLetter: String = "",
    val controller: Int = 0,
    val sounds: Boolean = true, val soundVolume: Int = 60, val vibration: Boolean = true, val animations: Boolean = true,
    /** The time in words, or in numbers. */
    val words: Boolean = true, val lastGame: Boolean = true,
    /** The name of Roost's copy of the wallpaper, "" for none, and Hearth's blur setting, 0 to 30. */
    val wallpaper: String = "", val bgBlur: Int = 12,
    /** The artwork of the game played last is behind the lockscreen, see [Artwork]. */
    val lastArt: Boolean = false,
    /** [prerelease] is null until the player chose: then a test version looks for test versions. */
    val autoUpdate: Boolean = true, val prerelease: Boolean? = null,
    val setupDone: Boolean = false, val setupStep: Int = 0, val tourDone: Boolean = false,
    val lastCheck: Long = 0, val toldVersion: String = "",
    /** When Android was asked for "Install apps" for an update, which goes on after that; 0 when none waits. */
    val goesOn: Long = 0,
    val hearthTheme: String = "", val hearthAccent: String = "", val hearthConfirm: String = "", val hearthLetter: String = "", val hearthVolume: Int = -1, val hearthBlur: Int = -1,
    val wrong: Int = 0, val forgottenLeft: Long = LockModel.FORGOTTEN_MS,
) {
    val tests: Boolean get() = prerelease ?: BuildConfig.VERSION_NAME.contains("-rc")
    companion object { val json = Json { ignoreUnknownKeys = true; encodeDefaults = true } }
}

/** The settings on the disk: never a half file, and the last good one beside it. */
class Store(private val dir: File) {
    private val file = File(dir, "settings.json"); private val spare = File(dir, "settings.old.json")
    private fun read(f: File) = runCatching { Settings.json.decodeFromString(Settings.serializer(), f.readText()) }.getOrNull()
    fun load(): Settings = read(file) ?: read(spare) ?: Settings()
    @Synchronized fun save(s: Settings) { dir.mkdirs(); if (read(file) != null) runCatching { file.copyTo(spare, overwrite = true) }; writeSafely(file, Settings.json.encodeToString(Settings.serializer(), s)) }
}
