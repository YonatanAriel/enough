package enough.core.rules

/** Something the owner wants to change about what is blocked. */
sealed interface RuleChange {
    /** Adds the rule, or replaces the one with the same id. A rule with a blank id is new. */
    data class SaveRule(val rule: Rule) : RuleChange

    data class RemoveRule(val id: String) : RuleChange

    data class SwitchSection(val section: Section, val isBlocked: Boolean) : RuleChange

    /** Turns all blocking off or on again. */
    data class Pause(val isPaused: Boolean) : RuleChange

    data class MoveDayStart(val minute: Int) : RuleChange

    /** Several changes at once, or a set of rules from a file. The start of the day moves as it always does. */
    data class ReplaceAll(val rules: RuleSet) : RuleChange
}

/** What a change leads to. Nothing is saved yet. */
sealed interface EditedRules {
    val rules: RuleSet

    /** May be saved at once. */
    data class Free(override val rules: RuleSet) : EditedRules

    /** Loosens something, so the text has to be typed before saving. */
    data class NeedsText(override val rules: RuleSet) : EditedRules
}
