package enough.app.data

import android.content.Context
import enough.app.guard.GuardLink
import enough.core.rules.RuleSet
import enough.core.rules.RuleSetJson
import java.io.File
import kotlinx.serialization.json.Json

/** The files both processes read. Only the screens write them; the guard is told when they change. */
class Stores(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val rulesFile = JsonFile(File(context.filesDir, "rules.json"), RuleSetJson::encode, RuleSetJson::decode)

    private val settingsFile = JsonFile(
        File(context.filesDir, "settings.json"),
        encode = { json.encodeToString(AppSettings.serializer(), it) },
        decode = { runCatching { json.decodeFromString(AppSettings.serializer(), it) }.getOrNull() },
    )

    var rules: RuleSet
        get() = rulesFile.read() ?: RuleSet()
        set(value) {
            rulesFile.write(value)
            GuardLink.rulesChanged(context)
        }

    var settings: AppSettings
        get() = settingsFile.read() ?: AppSettings()
        set(value) {
            settingsFile.write(value)
            GuardLink.rulesChanged(context)
        }
}
