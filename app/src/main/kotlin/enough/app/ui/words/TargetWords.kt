package enough.app.ui.words

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import enough.app.R
import enough.app.ui.components.LocalAppCatalog
import enough.core.rules.Budget
import enough.core.rules.Rule

private const val NAMED = 2

/** The names of everything a rule covers, apps first. Sites that only come along with an app are left out. */
@Composable
fun targetNames(rule: Rule): List<String> = rule.apps.map { appName(it) } + rule.sites.map(::isolated)

@Composable
fun appName(packageName: String): String = isolated(LocalAppCatalog.current.nameOf(packageName))

/** One app, or one site, that has minutes of its own. */
@Composable
fun budgetName(budget: Budget): String =
    budget.apps.firstOrNull()?.let { appName(it) } ?: isolated(budget.sites.first())

/** "Instagram, TikTok and 2 more" */
@Composable
fun listed(names: List<String>): String {
    val rest = names.size - NAMED
    return when {
        names.size == 2 -> stringResource(R.string.list_pair, names[0], names[1])
        rest <= 0 -> names.joinToString()
        else -> pluralStringResource(R.plurals.list_and_more, rest, names.take(NAMED).joinToString(), rest)
    }
}
