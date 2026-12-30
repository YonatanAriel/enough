package enough.core.rules

import enough.core.web.WebAddress

/**
 * Brings rules into the form that the guard, the server and the browser extension expect. A rule that has nothing to
 * block, or no time at which to block it, is dropped.
 */
internal class TidyRules(private val newId: () -> String) {

    operator fun invoke(rules: List<Rule>): List<Rule> {
        val taken = HashSet<String>()
        return rules.map(::tidy).filter(::canBlock).map { rule ->
            if (ID.matches(rule.id) && taken.add(rule.id)) rule else rule.copy(id = newId().also(taken::add))
        }
    }

    private fun tidy(rule: Rule) = rule.copy(
        name = rule.name.asReadableName(LONGEST_NAME),
        apps = rule.apps.filterTo(LinkedHashSet(), PACKAGE::matches),
        sites = rule.sites.mapNotNullTo(LinkedHashSet()) { WebAddress.parse(it)?.host },
        blockedHours = rule.blockedHours.filter { it.days.isNotEmpty() }.distinct(),
    )

    private fun canBlock(rule: Rule) =
        (rule.apps.isNotEmpty() || rule.sites.isNotEmpty()) && (rule.limit != null || rule.blockedHours.isNotEmpty())

    private companion object {
        const val LONGEST_NAME = 60
        val ID = Regex("[A-Za-z0-9_-]{1,64}")
        val PACKAGE = Regex("[A-Za-z0-9_.]{1,255}")
    }
}
