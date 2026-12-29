package app.hearth.roost.guard

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Writes [text] so that there is never half a file: beside it first, then in its place. */
fun writeSafely(file: File, text: String) {
    file.parentFile?.mkdirs()
    val tmp = File(file.parentFile, "." + file.name + ".new")
    tmp.outputStream().use { it.write(text.toByteArray()); it.fd.sync() }
    Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
}
