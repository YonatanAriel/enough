package enough.app.data.backup

import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream

/** Refuses to read more than [mostBytes], whatever the file claims about its size. */
internal class LimitedStream(source: InputStream, private val mostBytes: Long) : FilterInputStream(source) {
    private var bytesRead = 0L

    class TooLong : IOException("longer than allowed")

    override fun read(): Int = super.read().also { if (it >= 0) count(1) }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
        super.read(buffer, offset, length).also { if (it > 0) count(it) }

    private fun count(bytes: Int) {
        bytesRead += bytes
        if (bytesRead > mostBytes) throw TooLong()
    }
}
