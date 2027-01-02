package app.hearth.roost

import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle

/** The game played last, as Hearth tells it. [cover] and [art] can be missing. [start] asks Hearth to start it; Roost never starts an emulator itself. */
class Game(val id: String, val title: String, val system: String, val lastPlayed: Long, val cover: Bitmap?, val art: Bitmap?, val packages: List<String>, val start: PendingIntent?,
    /** The app that runs it shows the same card on its own screen, and says when: until then Roost's stays over everything. */
    val card: Boolean = false)

/**
 * Why X and "Hold to play" are hidden. The card is only there with [GAME_OPEN], and then says "STILL RUNNING". [words] is for the log, and never names a game or an app: null where
 * there is nothing to say, because no game is wanted or there is none.
 */
enum class NoPlay(val words: String?) { SWITCHED_OFF(null), NO_GAME(null), NO_WAY("Hearth gives no way to start the game"), UNKNOWN_APP("can’t tell which app is open"), GAME_OPEN("a game’s app is open") }

object LastGame {
    val uri: Uri get() = Uri.parse("content://${BuildConfig.HEARTH_PACKAGE}.roost")
    val changes: Uri get() = Uri.withAppendedPath(uri, "last")

    /** Asks Hearth. Null when Hearth isn't there, is too old, has no game, or something else went wrong. Takes a moment. */
    fun ask(ctx: Context): Game? = runCatching { read(ctx.contentResolver.call(uri, "last", null, null)) { a -> picture(ctx, a) } }.getOrNull()

    /** Only where the game's background is, without reading it. */
    fun art(ctx: Context): Art = runCatching { art(ctx.contentResolver.call(uri, "last", null, null)) }.getOrDefault(Art.Unknown)
    fun art(b: Bundle?): Art = if (b == null) Art.Unknown else b.getString("art")?.takeIf { it.isNotEmpty() && b.getInt("format", 0) >= 1 }?.let { Art.At(it) } ?: Art.None

    fun read(b: Bundle?, picture: (String) -> Bitmap?): Game? {
        if (b == null || b.isEmpty || b.getInt("format", 0) < 1) return null
        val title = b.getString("title").orEmpty(); if (title.isBlank()) return null
        fun pic(k: String) = b.getString(k)?.takeIf { it.isNotEmpty() }?.let { a -> runCatching { picture(a) }.getOrNull() }
        return Game(b.getString("id").orEmpty(), title, b.getString("system").orEmpty(), b.getLong("lastPlayed", 0), pic("cover"), pic("art"), b.getStringArrayList("packages").orEmpty().filterNotNull(), intent(b), b.getBoolean("card", false))
    }
    private fun intent(b: Bundle): PendingIntent? = runCatching { if (Build.VERSION.SDK_INT >= 33) b.getParcelable("play", PendingIntent::class.java) else @Suppress("DEPRECATION") b.getParcelable("play") }.getOrNull()
    /** Opened as a stream, and never larger than it has to be. */
    private fun picture(ctx: Context, address: String): Bitmap? {
        val u = Uri.parse(address); if (u.scheme != "content") return null
        val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }; ctx.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, size) }
        var n = 1; while (size.outWidth / (n * 2) >= 640 || size.outHeight / (n * 2) >= 640) n *= 2
        return ctx.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = n }) }
    }

    /**
     * Whether X may start [game], or why not. While one of the apps Hearth starts games with is open, or nobody can say what is open, another
     * game could cost progress that isn't saved.
     */
    fun why(game: Game?, open: String?, on: Boolean): NoPlay? = when {
        !on -> NoPlay.SWITCHED_OFF
        game == null -> NoPlay.NO_GAME
        game.start == null -> NoPlay.NO_WAY
        open == null -> NoPlay.UNKNOWN_APP
        open in game.packages -> NoPlay.GAME_OPEN
        else -> null
    }
}
