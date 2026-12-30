package enough.app.data

import android.util.AtomicFile
import java.io.File
import java.io.IOException

/**
 * One value in one text file. A write either happens completely or not at all, and the previous good version is kept
 * in case the newest one can't be read.
 */
class JsonFile<T : Any>(
    file: File,
    private val encode: (T) -> String,
    private val decode: (String) -> T?,
) {
    private val current = AtomicFile(file)
    private val lastGood = AtomicFile(File(file.path + ".good"))

    fun read(): T? = current.value() ?: lastGood.value()

    @Synchronized
    fun write(value: T) {
        current.value()?.let { lastGood.replace(encode(it)) }
        current.replace(encode(value))
    }

    private fun AtomicFile.value(): T? = try {
        decode(readFully().decodeToString())
    } catch (_: IOException) {
        null
    }

    private fun AtomicFile.replace(text: String) {
        val stream = startWrite()
        try {
            stream.write(text.encodeToByteArray())
            finishWrite(stream)
        } catch (failure: IOException) {
            failWrite(stream)
            throw failure
        }
    }
}
