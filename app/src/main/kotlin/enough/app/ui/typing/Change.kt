package enough.app.ui.typing

import enough.core.rules.RuleSet
import kotlinx.serialization.Serializable

/** Something that is made only after the text was typed. */
@Serializable
sealed interface Change {

    @Serializable
    data class Rules(val after: RuleSet) : Change

    /** The backup in the file [source], which leads to the rules in [after]. */
    @Serializable
    data class Backup(val source: String, val after: RuleSet) : Change

    /** A shorter text to type from now on. */
    @Serializable
    data class TextLength(val length: Int) : Change
}
