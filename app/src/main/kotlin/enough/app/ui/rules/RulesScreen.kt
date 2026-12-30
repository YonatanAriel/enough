package enough.app.ui.rules

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.components.Heading
import enough.app.ui.components.OutlineButton
import enough.app.ui.components.PAGE_MARGIN
import enough.app.ui.components.Page
import enough.app.ui.components.QuietText
import enough.app.ui.components.StrongButton
import enough.app.ui.components.SwitchRow
import enough.app.ui.components.TitleWithArrow
import enough.app.ui.components.pageMargin
import enough.app.ui.theme.palette
import enough.app.ui.words.detail
import enough.app.ui.words.ruleSentence
import enough.app.ui.words.title
import enough.core.rules.Rule
import enough.core.rules.RuleSet
import enough.core.rules.Section

/** Every rule in words, and the parts of apps that can be switched off. */
@Composable
fun RulesScreen(
    rules: RuleSet,
    onOpen: (id: String) -> Unit,
    onNew: () -> Unit,
    onSwitchSection: (Section, Boolean) -> Unit,
) {
    Page(stringResource(R.string.place_rules)) {
        if (rules.rules.isEmpty()) {
            QuietText(stringResource(R.string.rules_empty), Modifier.pageMargin())
            StrongButton(stringResource(R.string.first_rule_button), onNew, Modifier.pageMargin().fillMaxWidth())
        } else {
            Column { rules.rules.forEach { RuleInWords(it) { onOpen(it.id) } } }
            OutlineButton(stringResource(R.string.add_rule), onNew, Modifier.pageMargin(), icon = R.drawable.ic_add)
        }
        Sections(rules.sections, onSwitchSection)
    }
}

@Composable
private fun RuleInWords(rule: Rule, onOpen: () -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.open_rule), role = Role.Button, onClick = onOpen)
            .padding(horizontal = PAGE_MARGIN, vertical = 12.dp),
        Arrangement.spacedBy(2.dp),
    ) {
        TitleWithArrow(rule.name)
        Text(ruleSentence(rule), color = if (rule.enabled) palette.ink else palette.quietInk)
        if (!rule.enabled) Text(stringResource(R.string.rule_is_off), color = palette.blockedText)
    }
}

@Composable
private fun Sections(on: Set<Section>, onSwitch: (Section, Boolean) -> Unit) {
    Column {
        Heading(stringResource(R.string.sections_title), Modifier.pageMargin())
        QuietText(stringResource(R.string.sections_detail), Modifier.pageMargin().padding(top = 4.dp, bottom = 8.dp))
        Section.entries.forEach { section ->
            SwitchRow(
                stringResource(section.title),
                isOn = section in on,
                onChange = { onSwitch(section, it) },
                detail = stringResource(section.detail),
            )
        }
    }
}
