package enough.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.components.ChoiceRow
import enough.app.ui.components.Heading
import enough.app.ui.components.Page
import enough.app.ui.components.QuietButton
import enough.app.ui.components.SwitchRow
import enough.app.ui.components.WayBack
import enough.app.ui.components.pageMargin
import enough.app.ui.words.durationWords
import enough.core.rules.DailyLimit
import enough.core.rules.EditedRules
import enough.core.rules.Rule

/** Above this text size the footer would leave no room to edit, so it scrolls along instead. */
private const val LARGE_TEXT = 1.5f

/** The rule on one page: what, how long, when, and its name. */
@Composable
internal fun RulePage(
    draft: RuleDraft,
    dayStart: Int,
    suggestedName: String,
    edited: EditedRules,
    onPickApps: () -> Unit,
    onPickSites: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onLeave: () -> Unit,
) {
    val rule = draft.rule
    val change = { new: Rule -> draft.rule = new }
    val footer = @Composable { EditorFooter(draft, edited, onSave) }
    val isPinned = LocalDensity.current.fontScale < LARGE_TEXT

    Page(
        stringResource(if (draft.isNew) R.string.new_rule else R.string.edit_rule),
        WayBack.cross(onLeave),
        footer.takeIf { isPinned },
    ) {
        TargetsEditor(rule, change, onPickApps, onPickSites)
        LimitEditor(rule.limit) { change(rule.copy(limit = it)) }
        val limit = rule.limit
        if (limit != null && draft.targetCount > 1) SharingChoice(limit) { change(rule.copy(limit = it)) }
        HoursEditor(rule.blockedHours, dayStart) { change(rule.copy(blockedHours = it)) }
        if (draft.targetCount > 0) NameField(rule.name, suggestedName) { change(rule.copy(name = it)) }
        if (!draft.isNew) {
            SwitchRow(stringResource(R.string.rule_enabled), rule.enabled, { change(rule.copy(enabled = it)) })
            QuietButton(stringResource(R.string.delete_rule), onDelete, Modifier.pageMargin())
        }
        if (!isPinned) footer()
    }
}

/** Only asked when there is something to share. */
@Composable
private fun SharingChoice(limit: DailyLimit, onChange: (DailyLimit) -> Unit) {
    val duration = durationWords(limit.minutes)
    Column {
        ChoiceRow(
            stringResource(R.string.shared_title),
            isChosen = limit.shared,
            onChoose = { onChange(limit.copy(shared = true)) },
            detail = stringResource(R.string.shared_detail, duration),
        )
        ChoiceRow(
            stringResource(R.string.separate_title),
            isChosen = !limit.shared,
            onChoose = { onChange(limit.copy(shared = false)) },
            detail = stringResource(R.string.separate_detail, duration),
        )
    }
}

@Composable
private fun NameField(name: String, suggestion: String, onChange: (String) -> Unit) {
    Column(Modifier.pageMargin(), Arrangement.spacedBy(8.dp)) {
        Heading(stringResource(R.string.name_title))
        OutlinedTextField(
            value = name,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(suggestion) },
            singleLine = true,
        )
    }
}
