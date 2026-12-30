package enough.app.data

import android.content.Context
import enough.app.guard.GuardLink
import enough.app.sync.SyncSchedule
import enough.core.rules.RuleSet
import enough.core.rules.RuleSetJson
import java.io.File
import kotlinx.serialization.json.Json

/** The files both processes read. Only the screens write them; the guard is told when they change. */
class Stores(private val context: Context) {
    private val rulesFile = JsonFile(File(context.filesDir, "rules.json"), RuleSetJson::encode, RuleSetJson::decode)

    private val settingsFile = JsonFile(
        File(context.filesDir, "settings.json"),
        encode = { json.encodeToString(AppSettings.serializer(), it) },
        decode = { runCatching { json.decodeFromString(AppSettings.serializer(), it) }.getOrNull() },
    )

    var rules: RuleSet
        get() = rulesFile.read() ?: RuleSet()
        set(value) {
            save(value)
        }

    var settings: AppSettings
        get() = settingsFile.read() ?: AppSettings()
        set(value) {
            save(value)
        }

    /** Returns false, and keeps the old rules, when the phone is out of space. */
    fun save(rules: RuleSet): Boolean = rulesFile.write(rules).also { isSaved ->
        if (!isSaved) return@also
        GuardLink.rulesChanged(context)
        SyncSchedule(context).soon()
    }

    fun save(settings: AppSettings): Boolean = settingsFile.write(settings).also { isSaved ->
        if (isSaved) GuardLink.rulesChanged(context)
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    }
}
