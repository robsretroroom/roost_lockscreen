package app.hearth.roost

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Times and dates in words. */
object Words {
    private val hours = listOf("twelve", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven")

    /**
     * The time as one says it, in up to three lines. On the five minutes exactly "Quarter / to ten", one or two minutes later "Just past /
     * quarter / to ten", three or four later the next five minutes are near: "Nearly / ten / to ten". The full hour is "Ten / o’clock".
     */
    fun time(hour: Int, minute: Int): List<String> {
        val near = minute % 5; val five = minute / 5 * 5 + if (near >= 3) 5 else 0
        val h = hours[(hour + if (five > 30) 1 else 0) % 12]
        val (way, rest) = when (five) {
            0, 60 -> null to h
            30 -> "half" to "past $h"
            else -> { val m = if (five < 30) five else 60 - five; (when (m) { 5 -> "five"; 10 -> "ten"; 15 -> "quarter"; 20 -> "twenty"; else -> "twenty-five" }) to (if (five < 30) "past " else "to ") + h }
        }
        val l = when (near) { 0 -> if (way == null) listOf(rest, "o’clock") else listOf(way, rest); 1, 2 -> listOfNotNull("just past", way, rest); else -> listOfNotNull("nearly", way, rest) }
        return listOf(l[0].replaceFirstChar { it.uppercase() }) + l.drop(1)
    }
    /** The big numbers, without AM or PM. */
    fun numbers(hour: Int, minute: Int, h24: Boolean) = if (h24) "%02d:%02d".format(hour, minute) else "%d:%02d".format((hour + 11) % 12 + 1, minute)

    fun clock(t: Long, h24: Boolean): String = SimpleDateFormat(if (h24) "HH:mm" else "h:mm a", Locale.US).format(Date(t))
    /** "Tuesday, 29 December". */
    fun day(t: Long): String = SimpleDateFormat("EEEE, d MMMM", Locale.US).format(Date(t))
    fun of(t: Long): Pair<Int, Int> = Calendar.getInstance().apply { timeInMillis = t }.let { it.get(Calendar.HOUR_OF_DAY) to it.get(Calendar.MINUTE) }
    private fun date(t: Long) = Calendar.getInstance().apply { timeInMillis = t; set(Calendar.HOUR_OF_DAY, 12); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
    /** "Today, 20:15", "Yesterday", "12 Dec", "12 Dec 2025". Empty when nobody knows. */
    fun played(t: Long, now: Long, h24: Boolean): String { if (t <= 0) return ""
        val days = Math.round((date(now).timeInMillis - date(t).timeInMillis) / 86_400_000.0).toInt()
        return when { days <= 0 -> "Today, " + clock(t, h24); days == 1 -> "Yesterday"; else -> SimpleDateFormat(if (date(t).get(Calendar.YEAR) == date(now).get(Calendar.YEAR)) "d MMM" else "d MMM yyyy", Locale.US).format(Date(t)) } }
    /** "9:41", what is left of ten minutes. */
    fun left(ms: Long): String { val s = (ms + 999) / 1000; return "%d:%02d".format(s / 60, s % 60) }
}
