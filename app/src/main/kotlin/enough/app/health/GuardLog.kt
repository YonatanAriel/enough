package enough.app.health

import android.content.Context
import android.util.Log
import enough.app.data.JsonFile
import java.io.File
import java.io.IOException
import kotlinx.serialization.json.Json

/** Keeps the [GuardRecord] where both processes can read it. */
class GuardLog(context: Context) {
    private val file = JsonFile(
        File(context.filesDir, "guard.json"),
        encode = { Json.encodeToString(GuardRecord.serializer(), it) },
        decode = { runCatching { Json.decodeFromString(GuardRecord.serializer(), it) }.getOrNull() },
    )

    /** Null when the guard was never switched on. */
    fun read(): GuardRecord? = file.read()

    fun connected(now: Long = System.currentTimeMillis()) = write(GuardRecord(now))

    fun goodbye(now: Long = System.currentTimeMillis()) {
        read()?.let { write(it.copy(goodbyeAt = now)) }
    }

    /** A full disk may cost one wrong alert. It must not cost the guard. */
    private fun write(record: GuardRecord) = try {
        file.write(record)
    } catch (failure: IOException) {
        Log.w("Health", "guard record not saved", failure)
        Unit
    }
}
