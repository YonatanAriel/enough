package enough.app.ui.contract

import enough.core.rules.RuleSet
import kotlinx.coroutines.flow.StateFlow

/** Reads and changes the rules. */
interface RulesActions {
    val current: StateFlow<RuleSet>

    /** Applies [after] at once, unless it loosens something. */
    suspend fun save(after: RuleSet): SaveResult

    /** Applies [after] also when it loosens something. Only for use after the text was typed. */
    suspend fun saveTyped(after: RuleSet): SaveResult
}

enum class SaveResult {
    SAVED,
    NEEDS_TEXT,

    /** More than there is room for. The old rules still hold. */
    TOO_MUCH,

    /** The phone is out of space. The old rules still hold. */
    FAILED,
}
