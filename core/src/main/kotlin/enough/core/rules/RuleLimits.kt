package enough.core.rules

/** What there is too much of. */
enum class RuleExcess { RULES, APPS_IN_RULE, SITES_IN_RULE, SITES, HOURS_IN_RULE, SIZE }

/**
 * How much the rules may hold: more than anybody needs, and little enough for the server and the browser extension,
 * which refuse longer lists.
 */
object RuleLimits {
    const val RULES = 50
    const val APPS_IN_RULE = 200

    /** Together with the sites that come along with the apps. */
    const val SITES_IN_RULE = 200
    const val SITES = 1000
    const val HOURS_IN_RULE = 14

    /** In JSON. Leaves room for some history in the same request to the server. */
    const val BYTES = 100 * 1024

    /** Null when everything fits. */
    fun excessOf(rules: RuleSet): RuleExcess? = when {
        rules.rules.size > RULES -> RuleExcess.RULES
        rules.rules.any { it.apps.size > APPS_IN_RULE } -> RuleExcess.APPS_IN_RULE
        rules.rules.any { it.allSites.size > SITES_IN_RULE } -> RuleExcess.SITES_IN_RULE
        rules.rules.sumOf { it.allSites.size } > SITES -> RuleExcess.SITES
        rules.rules.any { it.blockedHours.size > HOURS_IN_RULE } -> RuleExcess.HOURS_IN_RULE
        RuleSetJson.encode(rules).encodeToByteArray().size > BYTES -> RuleExcess.SIZE
        else -> null
    }
}
