package enough.core.rules

/** What a change of the rules leads to. Nothing is saved yet. */
sealed interface EditedRules {
    /** May be saved at once. */
    data class Free(val rules: RuleSet) : EditedRules

    /** Loosens something, so the text has to be typed before saving. */
    data class NeedsText(val rules: RuleSet) : EditedRules

    /** Holds more than [RuleLimits] allow, so it can't be saved at all. */
    data class TooMuch(val excess: RuleExcess) : EditedRules
}
