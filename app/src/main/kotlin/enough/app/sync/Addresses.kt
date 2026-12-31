package enough.app.sync

import kotlinx.serialization.builtins.SetSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonTransformingSerializer

/** A list of addresses. Earlier versions of the app wrote a single one in its place. */
internal object Addresses : JsonTransformingSerializer<Set<String>>(SetSerializer(String.serializer())) {
    override fun transformDeserialize(element: JsonElement): JsonElement = when (element) {
        JsonNull -> JsonArray(emptyList())
        is JsonPrimitive -> JsonArray(listOf(element))
        else -> element
    }
}
