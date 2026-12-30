package enough.app.widget

import android.content.Context
import android.util.Log
import enough.app.data.JsonFile
import java.io.File
import java.io.IOException
import kotlinx.serialization.json.Json

/** The last content, for a widget that is added or redrawn while the guard has nothing new to say. */
class WidgetMemory(context: Context) {
    private val file = JsonFile(
        File(context.filesDir, "widget.json"),
        encode = { Json.encodeToString(WidgetContent.serializer(), it) },
        decode = { runCatching { Json.decodeFromString(WidgetContent.serializer(), it) }.getOrNull() },
    )

    fun read(): WidgetContent? = file.read()

    fun write(content: WidgetContent) = try {
        file.write(content)
    } catch (failure: IOException) {
        Log.w("Widget", "content not saved", failure)
        Unit
    }
}
