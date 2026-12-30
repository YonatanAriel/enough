package enough.app.data.backup

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.encodeToStream

/** What became of a file that was picked to be read. */
sealed interface ReadBackup {
    data class Read(val backup: Backup) : ReadBackup

    /** Not one of our files, or only part of one. */
    data object Damaged : ReadBackup

    /** Made by a newer version of this app. */
    data object Newer : ReadBackup
    data object TooLarge : ReadBackup

    /** The place it is stored in doesn't answer. */
    data object Unreachable : ReadBackup
}

/** Reads and writes a [Backup] piece by piece, so the text is never in memory as a whole. */
@OptIn(ExperimentalSerializationApi::class)
class BackupJson(private val mostBytes: Long = MOST_BYTES) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    @Serializable
    private class Header(val version: Int)

    fun write(backup: Backup, stream: OutputStream) = json.encodeToStream(Backup.serializer(), backup, stream)

    /** [open] is called twice: a newer file may look different, so its version is read before anything else. */
    fun read(open: () -> InputStream): ReadBackup = try {
        val header = open().use { json.decodeFromStream(Header.serializer(), LimitedStream(it, mostBytes)) }
        when {
            header.version > Backup.FORMAT_VERSION -> ReadBackup.Newer
            header.version < 1 -> ReadBackup.Damaged
            else -> open().use {
                ReadBackup.Read(json.decodeFromStream(Backup.serializer(), LimitedStream(it, mostBytes)))
            }
        }
    } catch (_: LimitedStream.TooLong) {
        ReadBackup.TooLarge
    } catch (_: IOException) {
        ReadBackup.Unreachable
    } catch (_: IllegalArgumentException) {
        ReadBackup.Damaged
    }

    private companion object {
        /** More than ten times what 400 busy days need. */
        const val MOST_BYTES = 64L * 1024 * 1024
    }
}
