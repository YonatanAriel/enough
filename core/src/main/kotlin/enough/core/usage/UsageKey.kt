package enough.core.usage

import enough.core.rules.Section
import enough.core.rules.Visit
import enough.core.rules.isPackageName
import enough.core.web.WebAddress

/** Names under which time is stored and synced. */
object UsageKey {
    const val APP = "app:"
    const val SITE = "site:"
    const val SECTION = "section:"

    fun app(packageName: String) = APP + packageName
    fun site(host: String) = SITE + host
    fun section(section: Section) = SECTION + section.name

    /** False for anything this app would never store, such as a line in a file that was changed by hand. */
    fun isValid(key: String): Boolean = when {
        key.startsWith(APP) -> key.removePrefix(APP).isPackageName()
        key.startsWith(SITE) -> WebAddress.isHost(key.removePrefix(SITE))
        else -> Section.entries.any { key == section(it) }
    }

    /** One visit is time in the app, and also time on the site or in the section. */
    fun of(visit: Visit): Set<String> = setOfNotNull(
        app(visit.app),
        visit.host?.let(::site),
        visit.section?.let(::section),
    )
}
