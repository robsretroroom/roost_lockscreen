package app.hearth.roost.guard

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** The buttons a combination may have, by their place on the controller: a swapped letter changes nothing. Start and Select are never among them. */
enum class Place { UP, DOWN, LEFT, RIGHT, SOUTH, EAST, WEST, NORTH, L1, R1, L2, R2 }

/** The button combination. Only its length and a salted hash are kept, in a file of its own: not in the settings, not in the log. */
class Combination(private val file: File) {
    @Serializable private data class Kept(val salt: String, val hash: String, val length: Int, val rounds: Int)
    @Volatile private var kept: Kept? = runCatching { Json.decodeFromString(Kept.serializer(), file.readText()) }.getOrNull()?.takeIf { it.length in SHORTEST..LONGEST }

    val set: Boolean get() = kept != null
    /** How many presses it has: Roost checks by itself after the last one. */
    val length: Int get() = kept?.length ?: 0

    fun save(l: List<Place>) {
        require(l.size in SHORTEST..LONGEST)
        val salt = ByteArray(16).also(SecureRandom()::nextBytes); val k = Kept(hex(salt), hex(hash(l, salt, ROUNDS)), l.size, ROUNDS)
        writeSafely(file, Json.encodeToString(Kept.serializer(), k)); kept = k
    }
    fun right(l: List<Place>): Boolean { val k = kept ?: return false; return l.size == k.length && MessageDigest.isEqual(hash(l, bytes(k.salt), k.rounds), bytes(k.hash)) }
    fun remove() { kept = null; file.delete() }

    companion object {
        const val SHORTEST = 4; const val LONGEST = 8; private const val ROUNDS = 60_000
        private fun hash(l: List<Place>, salt: ByteArray, rounds: Int) = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(l.joinToString(" ") { it.name }.toCharArray(), salt, rounds, 256)).encoded
        private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }
        private fun bytes(s: String) = ByteArray(s.length / 2) { s.substring(2 * it, 2 * it + 2).toInt(16).toByte() }
    }
}
