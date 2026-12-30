package enough.app.ui.typing

import enough.core.rules.Rule
import enough.core.rules.RuleSet
import enough.core.rules.Section

/** What exactly is different between two sets of rules, so that the screen can name it. */
sealed interface ChangeKind {
    data object TurnOff : ChangeKind
    data class OpenSections(val sections: Set<Section>) : ChangeKind
    data class DeleteRule(val rule: Rule) : ChangeKind
    data class SwitchOffRule(val rule: Rule) : ChangeKind
    data class RaiseLimit(val rule: Rule, val from: Int, val to: Int) : ChangeKind
    data class EditRule(val before: Rule, val after: Rule) : ChangeKind
    data object ReplaceAll : ChangeKind

    companion object {
        fun between(before: RuleSet, after: RuleSet): ChangeKind {
            val changed = before.rules.filter { it !in after.rules }
            val added = after.rules.map { it.id } - before.rules.map { it.id }.toSet()
            val old = changed.singleOrNull()
            return when {
                after.paused && !before.paused -> TurnOff
                changed.isEmpty() -> OpenSections(before.sections - after.sections)
                old == null || added.isNotEmpty() -> ReplaceAll
                else -> ofRule(old, after)
            }
        }

        private fun ofRule(old: Rule, after: RuleSet): ChangeKind {
            val new = after.rules.find { it.id == old.id }
            return when {
                new == null -> DeleteRule(old)
                old.enabled && !new.enabled -> SwitchOffRule(old)
                old.isOnlyRaisedTo(new) -> RaiseLimit(new, old.limit!!.minutes, new.limit!!.minutes)
                else -> EditRule(old, new)
            }
        }

        private fun Rule.isOnlyRaisedTo(new: Rule): Boolean {
            val from = limit ?: return false
            val to = new.limit ?: return false
            return to.minutes > from.minutes && copy(limit = from.copy(minutes = to.minutes)) == new
        }
    }
}
