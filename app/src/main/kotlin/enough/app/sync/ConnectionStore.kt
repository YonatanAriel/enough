package enough.app.sync

import android.content.Context
import enough.app.data.JsonFile
import enough.core.sync.Connection
import java.io.File
import java.net.URI
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Remembers the owner's server. The key is encrypted, and neither is part of a backup. */
class ConnectionStore(context: Context, private val box: SecretBox = SecretBox()) {

    @Serializable
    private class Saved(val url: String, val sealedKey: String)

    private val path = File(context.filesDir, "connection.json")
    private val file = JsonFile(
        path,
        encode = { Json.encodeToString(Saved.serializer(), it) },
        decode = { runCatching { Json.decodeFromString(Saved.serializer(), it) }.getOrNull() },
    )

    /** Cheap enough to ask on every change of a rule. */
    val exists: Boolean get() = path.exists()

    /** The address alone, which needs no key to be opened. */
    fun host(): String? = file.read()?.let { URI(it.url).host }

    /** Null when nothing is connected, or when the key can no longer be opened. */
    fun read(): Connection? {
        val saved = file.read() ?: return null
        return box.open(saved.sealedKey, label = saved.url)?.let { Connection(saved.url, it) }
    }

    fun save(connection: Connection): Boolean {
        val sealed = box.seal(connection.key, label = connection.url) ?: return false
        return file.write(Saved(connection.url, sealed))
    }

    fun delete() = file.delete()
}
