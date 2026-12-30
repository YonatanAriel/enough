package enough.app.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import enough.app.R
import enough.app.ui.components.Question
import enough.app.ui.time.LocalNow
import enough.app.ui.words.listed
import enough.app.ui.words.targetNames
import enough.core.rules.Rule
import enough.core.rules.RuleEditor
import enough.core.rules.RuleSet

private enum class EditorPage { RULE, APPS, SITES }

/** Writes a rule. Choosing apps and websites are pages of their own, so that the rule itself stays short. */
@Composable
fun RuleEditorScreen(rules: RuleSet, draft: RuleDraft, sitesUsedLately: List<String>, actions: EditorActions) {
    var page by rememberSaveable { mutableStateOf(EditorPage.RULE) }
    var isLeaving by rememberSaveable { mutableStateOf(false) }
    val backToRule = { page = EditorPage.RULE }
    val leave = { if (draft.hasChanged) isLeaving = true else actions.onLeave() }

    BackHandler(onBack = if (page == EditorPage.RULE) leave else backToRule)
    when (page) {
        EditorPage.RULE -> {
            val rule = draft.finished(suggestedName(draft.rule))
            val now = LocalNow.current
            val edited = remember(rules, rule) { RuleEditor().edit(rules, rules.withRule(rule), now) }
            RulePage(
                draft = draft,
                dayStart = rules.dayStartMinute,
                suggestedName = suggestedName(draft.rule),
                edited = edited,
                onPickApps = { page = EditorPage.APPS },
                onPickSites = { page = EditorPage.SITES },
                onSave = { actions.onSave(rule) },
                onDelete = { actions.onDelete(draft.original.id) },
                onLeave = leave,
            )
        }
        EditorPage.APPS -> AppPicker(draft.rule.apps, { draft.rule = draft.rule.copy(apps = it) }, backToRule)
        EditorPage.SITES -> SitePicker(
            draft.rule.sites,
            sitesUsedLately,
            { draft.rule = draft.rule.copy(sites = it) },
            backToRule,
        )
    }
    if (isLeaving) UnsavedQuestion(onLeave = actions.onLeave, onStay = { isLeaving = false })
}

class EditorActions(val onSave: (Rule) -> Unit, val onDelete: (id: String) -> Unit, val onLeave: () -> Unit)

@Composable
private fun suggestedName(rule: Rule): String {
    val names = targetNames(rule).map { it.trim('\u2068', '\u2069') }
    return if (names.isEmpty()) "" else listed(names)
}

@Composable
private fun UnsavedQuestion(onLeave: () -> Unit, onStay: () -> Unit) = Question(
    title = stringResource(R.string.unsaved_title),
    confirm = stringResource(R.string.unsaved_stay),
    onConfirm = onStay,
    dismiss = stringResource(R.string.unsaved_leave),
    onDismiss = onLeave,
    onOutside = onStay,
) { Text(stringResource(R.string.unsaved_detail)) }
