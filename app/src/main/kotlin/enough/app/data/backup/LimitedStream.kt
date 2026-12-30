package enough.app.data.backup

import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream

/**
 * Refuses to read more than [mostBytes], whatever the file claims about its size. It also refuses more than
 * [mostEntries], because millions of tiny ones take up far more memory than the file. Every entry follows a comma.
 */
internal class LimitedStream(source: InputStream, private val mostBytes: Long, private val mostEntries: Int) :
    FilterInputStream(source) {
    private var bytesRead = 0L
    private var entriesRead = 0

    class TooLong : IOException("longer than allowed")

    override fun read(): Int = super.read().also { if (it >= 0) count(bytes = 1, entries = if (it == COMMA) 1 else 0) }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
        super.read(buffer, offset, length).also { size ->
            if (size > 0) count(size, entries = (offset until offset + size).count { buffer[it].toInt() == COMMA })
        }

    private fun count(bytes: Int, entries: Int) {
        bytesRead += bytes
        entriesRead += entries
        if (bytesRead > mostBytes || entriesRead > mostEntries) throw TooLong()
    }

    private companion object {
        const val COMMA = ','.code
    }
}
