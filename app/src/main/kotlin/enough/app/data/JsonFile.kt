package enough.app.data

import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * One value in one text file. A write either happens completely or not at all, and the previous good version is kept
 * in case the newest one can't be read.
 */
class JsonFile<T : Any>(
    private val file: File,
    private val encode: (T) -> String,
    private val decode: (String) -> T?,
) {
    private val fresh = File(file.path + ".new")
    private val lastGood = File(file.path + ".good")

    fun read(): T? = file.value() ?: lastGood.value()

    /** Returns false, and leaves the old value in place, when the phone is out of space. */
    @Synchronized
    fun write(value: T): Boolean = try {
        fresh.writeToDisk(encode(value))
        if (file.value() != null) file.renameTo(lastGood)
        fresh.renameTo(file)
    } catch (_: IOException) {
        fresh.delete()
        false
    }

    @Synchronized
    fun delete() {
        listOf(file, lastGood, fresh).forEach(File::delete)
    }

    private fun File.value(): T? = try {
        decode(readText())
    } catch (_: IOException) {
        null
    }

    /** Waits until the text is really on the disk. Otherwise a power cut could leave an empty file behind. */
    private fun File.writeToDisk(text: String) = FileOutputStream(this).use { stream ->
        stream.write(text.encodeToByteArray())
        stream.fd.sync()
    }
}
