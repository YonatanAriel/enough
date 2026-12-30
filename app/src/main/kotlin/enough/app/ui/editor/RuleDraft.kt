package enough.app.ui.editor

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import enough.core.rules.Rule
import kotlinx.serialization.json.Json

/** A rule while it is being written. Survives rotation and leaving the app. */
@Stable
class RuleDraft(val original: Rule, val isNew: Boolean, rule: Rule = original) {
    var rule by mutableStateOf(rule)

    val hasChanged: Boolean get() = rule != original

    val targetCount: Int get() = rule.apps.size + rule.sites.size

    /** What is still missing before this can be saved. */
    val missing: Missing?
        get() = when {
            targetCount == 0 -> Missing.TARGETS
            rule.limit == null && rule.blockedHours.isEmpty() -> Missing.LIMIT
            rule.blockedHours.any { it.days.isEmpty() } -> Missing.DAYS
            else -> null
        }

    /** The rule as it will be saved. A name that was left empty becomes [suggestedName]. */
    fun finished(suggestedName: String): Rule = rule.copy(name = rule.name.trim().ifEmpty { suggestedName })

    companion object {
        val Saver: Saver<RuleDraft, *> = listSaver(
            save = { listOf(encode(it.original), it.isNew, encode(it.rule)) },
            restore = { (original, isNew, rule) -> RuleDraft(decode(original), isNew as Boolean, decode(rule)) },
        )

        private fun encode(rule: Rule) = Json.encodeToString(Rule.serializer(), rule)

        private fun decode(text: Any) = Json.decodeFromString(Rule.serializer(), text as String)
    }
}

enum class Missing { TARGETS, LIMIT, DAYS }
