package enough.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.components.AppIcon
import enough.app.ui.components.Heading
import enough.app.ui.components.OutlineButton
import enough.app.ui.components.SiteIcon
import enough.app.ui.components.SwitchRow
import enough.app.ui.components.pageMargin
import enough.app.ui.words.appName
import enough.app.ui.words.isolated
import enough.core.rules.Rule
import enough.core.web.CompanionSites

/** What the rule covers. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TargetsEditor(rule: Rule, onChange: (Rule) -> Unit, onPickApps: () -> Unit, onPickSites: () -> Unit) {
    Column {
        Heading(stringResource(R.string.targets_title), Modifier.pageMargin().padding(bottom = 4.dp))
        rule.apps.forEach { app ->
            TargetRow({ AppIcon(app) }, appName(app)) { onChange(rule.copy(apps = rule.apps - app)) }
        }
        rule.sites.forEach { site ->
            TargetRow({ SiteIcon() }, isolated(site)) { onChange(rule.copy(sites = rule.sites - site)) }
        }
        FlowRow(Modifier.pageMargin().padding(top = 8.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
            OutlineButton(stringResource(R.string.add_apps), onPickApps, icon = R.drawable.ic_app)
            OutlineButton(stringResource(R.string.add_sites), onPickSites, icon = R.drawable.ic_site)
        }
        CompanionSwitch(rule, onChange)
    }
}

/** Only shown when one of the chosen apps has a website. */
@Composable
private fun CompanionSwitch(rule: Rule, onChange: (Rule) -> Unit) {
    val sites = rule.apps.flatMap(CompanionSites::of).distinct()
    if (sites.isEmpty()) return
    SwitchRow(
        stringResource(R.string.include_sites),
        isOn = rule.includeCompanionSites,
        onChange = { onChange(rule.copy(includeCompanionSites = it)) },
        modifier = Modifier.padding(top = 8.dp),
        detail = sites.joinToString(transform = ::isolated),
    )
}
