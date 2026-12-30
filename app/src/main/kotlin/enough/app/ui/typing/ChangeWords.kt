package enough.app.ui.typing

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import enough.app.R
import enough.app.ui.words.durationWords
import enough.app.ui.words.isolated
import enough.app.ui.words.ruleSentence
import enough.app.ui.words.title
import enough.core.rules.RuleSet

/** The exact change in words. [before] and [after] are only needed when the title can't say it all. */
data class ChangeWords(val title: String, val before: String? = null, val after: String? = null)

@Composable
fun changeWords(change: Change, rules: RuleSet, currentLength: Int): ChangeWords = when (change) {
    is Change.Rules -> rulesWords(ChangeKind.between(rules, change.after))
    is Change.Backup -> ChangeWords(
        stringResource(R.string.change_replace_all),
        after = change.after.rules.joinToString { isolated(it.name) }.ifEmpty { null },
    )
    is Change.TextLength -> ChangeWords(
        stringResource(R.string.change_text_length),
        before = pluralStringResource(R.plurals.letters, currentLength, currentLength),
        after = pluralStringResource(R.plurals.letters, change.length, change.length),
    )
}

@Composable
private fun rulesWords(kind: ChangeKind): ChangeWords = when (kind) {
    ChangeKind.TurnOff -> ChangeWords(
        stringResource(R.string.change_turn_off),
        after = stringResource(R.string.change_turn_off_after),
    )
    ChangeKind.ReplaceAll -> ChangeWords(stringResource(R.string.change_replace_all))
    is ChangeKind.OpenSections -> {
        val names = kind.sections.map { stringResource(it.title) }.joinToString()
        ChangeWords(stringResource(R.string.change_open_section, names))
    }
    is ChangeKind.DeleteRule ->
        ChangeWords(stringResource(R.string.change_delete, isolated(kind.rule.name)), before = ruleSentence(kind.rule))
    is ChangeKind.SwitchOffRule ->
        ChangeWords(
            stringResource(R.string.change_switch_off, isolated(kind.rule.name)),
            before = ruleSentence(kind.rule),
        )
    is ChangeKind.RaiseLimit ->
        ChangeWords(raiseWords(isolated(kind.rule.name), durationWords(kind.from), durationWords(kind.to)))
    is ChangeKind.EditRule -> ChangeWords(
        stringResource(R.string.change_edit, isolated(kind.after.name)),
        before = ruleSentence(kind.before),
        after = ruleSentence(kind.after),
    )
}

@Composable
private fun raiseWords(rule: String, from: String, to: String) = stringResource(R.string.change_raise, rule, from, to)
