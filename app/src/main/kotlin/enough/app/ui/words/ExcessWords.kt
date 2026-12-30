package enough.app.ui.words

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import enough.app.R
import enough.core.rules.RuleExcess
import enough.core.rules.RuleLimits

/** Why a rule can't be saved, and how much there is room for. */
@Composable
fun RuleExcess.words(): String = when (this) {
    RuleExcess.RULES -> stringResource(R.string.too_many_rules, RuleLimits.RULES)
    RuleExcess.APPS_IN_RULE -> stringResource(R.string.too_many_apps, RuleLimits.APPS_IN_RULE)
    RuleExcess.SITES_IN_RULE -> stringResource(R.string.too_many_sites, RuleLimits.SITES_IN_RULE)
    RuleExcess.SITES -> stringResource(R.string.too_many_sites_together, RuleLimits.SITES)
    RuleExcess.HOURS_IN_RULE -> stringResource(R.string.too_many_hours, RuleLimits.HOURS_IN_RULE)
    RuleExcess.SIZE -> stringResource(R.string.rules_too_long)
}
