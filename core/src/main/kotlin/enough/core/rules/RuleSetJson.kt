package enough.core.rules

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Reads and writes [RuleSet] as JSON. Unknown fields are ignored, unknown versions are refused. */
object RuleSetJson {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    fun encode(rules: RuleSet): String = json.encodeToString(RuleSet.serializer(), rules)

    /** Returns null when [text] is damaged or was written by a newer version. */
    fun decode(text: String): RuleSet? = try {
        json.decodeFromString(RuleSet.serializer(), text).takeIf { it.version == RuleSet.FORMAT_VERSION }
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
}
