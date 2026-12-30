package enough.app.ui.contract

import enough.core.rules.RuleSet
import kotlinx.coroutines.flow.StateFlow

/** Reads and changes the rules. */
interface RulesActions {
    val current: StateFlow<RuleSet>

    /** Applies [after] at once, unless it loosens something. */
    fun save(after: RuleSet): SaveResult

    /** Applies [after] whatever it changes. Only for use after the text was typed. */
    fun saveTyped(after: RuleSet): SaveResult

    /** Moves the start of the day. Always free, because it can't win back time. */
    fun moveDayStart(minute: Int)
}

/** [FAILED] means that the phone is out of space, and the old rules still hold. */
enum class SaveResult { SAVED, NEEDS_TEXT, FAILED }
