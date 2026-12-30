package enough.core.screen

import enough.core.rules.RuleSet
import enough.core.web.Browsers

/** Decides which open apps have to be read from the inside. Reading costs battery, so it needs a reason. */
class LookInside(rules: RuleSet, recordSites: Boolean) {
    private val sections = rules.activeSections
    private val readsBrowsers =
        recordSites || sections.isNotEmpty() || rules.activeRules.any { it.allSites.isNotEmpty() }

    fun isNeeded(app: String): Boolean =
        if (Browsers.isBrowser(app)) readsBrowsers else sections.any { it.app == app }
}
