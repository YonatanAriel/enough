package enough.core.sync

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Writes what is sent and reads what comes back. */
object SyncJson {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    fun encode(body: SyncBody): String = json.encodeToString(SyncBody.serializer(), body)

    /** False for anything that isn't a plain yes, for example the sign-in page of a hotel network. */
    fun isAccepted(answer: String): Boolean = try {
        json.decodeFromString(SyncAnswer.serializer(), answer).ok
    } catch (_: SerializationException) {
        false
    }
}
